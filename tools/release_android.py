"""Build and stage Lift Android. Only --publish writes to GitHub and configured CNB."""
import argparse
import hashlib
import json
import os
from pathlib import Path
import re
import shutil
import subprocess
import sys
import tempfile
from urllib.parse import urljoin, urlsplit
from urllib.request import HTTPRedirectHandler, Request, build_opener

ROOT = Path(__file__).resolve().parents[1]
ANDROID = ROOT / "android"
REPO = "iamshen/Lift"
CNB = (ROOT / "cnb-repo.txt").read_text(encoding="utf-8").strip()
CERT = "d1965affeb4446df83ba9c0b1fefcb32051a26f22e5aaa7e589e75d575f94186"


def run(*args, capture=False, cwd=ROOT):
    result = subprocess.run(args, cwd=cwd, check=True, stdout=subprocess.PIPE if capture else None)
    return result.stdout.decode("utf-8", errors="replace").strip() if capture else None


def require(condition, reason):
    if not condition:
        sys.exit(reason)


def stage(apk):
    sdk = os.getenv("ANDROID_HOME") or os.getenv("ANDROID_SDK_ROOT")
    require(sdk, "请设置 ANDROID_HOME")
    tools = Path(sdk) / "build-tools/37.0.0"
    signer = tools / ("apksigner.bat" if os.name == "nt" else "apksigner")
    certs = run(signer, "verify", "--print-certs", apk, capture=True)
    require(re.findall(r"certificate SHA-256 digest: ([0-9a-f]+)", certs) == [CERT], "签名与首发证书不符")
    info = run(tools / ("aapt.exe" if os.name == "nt" else "aapt"), "dump", "badging", apk, capture=True)
    match = re.match(r"package: name='app\.lift\.practice' versionCode='(\d+)' versionName='(\d+\.\d+\.\d+)'", info)
    require(match and "application-debuggable" not in info, "包名、正式版本号或调试标志异常")
    code, version = match.groups()
    changelog = (ROOT / "CHANGELOG.md").read_text(encoding="utf-8")
    section = re.search(rf"^## {re.escape(version)} · Android\s*$(.*?)(?=^## |\Z)", changelog, re.M | re.S)
    require(section, f"缺少 ## {version} · Android")
    notes = re.findall(r"^- (.+)$", section[1], re.M)
    require(notes, "缺少更新条目")
    directory = ANDROID / "build/releases" / f"v{version}"
    directory.mkdir(parents=True, exist_ok=True)
    target = directory / f"Lift-v{version}.apk"
    shutil.copyfile(apk, target)
    require(0 < target.stat().st_size <= 100_000_000 and 0 < int(code) <= 2100000000, "超出客户端范围")
    digest = hashlib.sha256(target.read_bytes()).hexdigest()
    checksum = target.with_suffix(".apk.sha256")
    checksum.write_bytes(f"{digest}  {target.name}\n".encode())
    data = dict(versionCode=int(code), versionName=version, apk=target.name,
                size=target.stat().st_size, sha256=digest, releaseNotes=notes)
    manifest = directory / "update.json"
    manifest.write_bytes(json.dumps(data, indent=2, ensure_ascii=False).encode())
    require(manifest.stat().st_size <= 65536, "更新说明过长")
    print(directory, digest)
    return data, [target, checksum, manifest]


class NoRedirect(HTTPRedirectHandler):
    def redirect_request(self, *args):
        return None


def cnb_token():
    token = os.getenv("LIFT_CNB_TOKEN")
    if not token and os.name == "nt":
        try:
            import pywintypes
            import win32cred
        except ImportError:
            sys.exit("请安装 pywin32 读取 Windows 凭据，或配置 LIFT_CNB_TOKEN")
        try:
            credential = win32cred.CredRead(f"Lift/CNB/{CNB}", win32cred.CRED_TYPE_GENERIC)
        except pywintypes.error as exc:
            if exc.winerror != 1168:
                raise
        else:
            token = credential["CredentialBlob"].decode("utf-16-le")
    require(token, f"请配置 Lift/CNB/{CNB} 凭据或 LIFT_CNB_TOKEN")
    return token


def cnb_request(method, url, payload=None):
    headers = {}
    if method == "PUT":
        require(urlsplit(url).scheme == "https", "CNB 上传地址异常")
        body = payload
        headers["Content-Type"] = "application/octet-stream"
    else:
        require(url.startswith("https://api.cnb.cool/"), "CNB API 地址异常")
        headers["Authorization"] = "Bearer " + cnb_token()
        headers["Accept"] = "application/vnd.cnb.api+json"
        headers["Content-Type"] = "application/json"
        body = json.dumps(payload).encode() if payload is not None else None
    request = Request(url, data=body, headers=headers, method=method)
    with build_opener(NoRedirect()).open(request, timeout=180) as response:
        raw = response.read()
        return json.loads(raw) if raw and method != "PUT" else None


def cnb_draft(tag, notes, files):
    api = f"https://api.cnb.cool/{CNB}/-/releases"
    draft = cnb_request("POST", api, dict(tag_name=tag, name=f"轻提 Lift {tag}",
                        body=notes, target_commitish="main", draft=True))
    endpoint = f"{api}/{draft['id']}"
    for file in files:
        upload = cnb_request("POST", endpoint + "/asset-upload-url",
                             dict(asset_name=file.name, size=file.stat().st_size, ttl=0))
        cnb_request("PUT", upload["upload_url"], file.read_bytes())
        cnb_request("POST", urljoin(api + "/", upload["verify_url"]))
    return endpoint


def publish(data, files):
    version = data["versionName"]
    tag = f"v{version}"
    sha = run("git", "rev-parse", "HEAD", capture=True)
    require(run("git", "rev-parse", f"{tag}^{{commit}}", capture=True) == sha, "本地标签必须对应 HEAD")
    remote = run("gh", "api", f"repos/{REPO}/commits/{tag}", "--jq", ".sha", capture=True)
    require(remote == sha, "远端标签必须对应 HEAD")
    gh = ["gh", "release"]
    repo = ["--repo", REPO]
    latest = run(*gh, "view", *repo, "--json", "tagName", "--jq", ".tagName", capture=True)
    require(tuple(map(int, version.split("."))) > tuple(map(int, latest.removeprefix("v").split("."))), "版本必须递增")
    with tempfile.TemporaryDirectory() as tmp:
        if latest == "v1.1.0":
            previous = 3  # Last release without update.json
        else:
            run(*gh, "download", latest, *repo, "--pattern", "update.json", "--dir", tmp)
            previous = json.loads((Path(tmp) / "update.json").read_bytes())["versionCode"]
        require(data["versionCode"] > previous, "versionCode 必须递增")
        notes = Path(tmp) / "notes.md"
        notes.write_bytes("\n".join("- " + n for n in data["releaseNotes"]).encode())
        if CNB:
            endpoint = cnb_draft(tag, notes.read_text(encoding="utf-8"), files)
        run(*gh, "create", tag, *repo, "--verify-tag", "--draft", "--title", f"轻提 Lift {version}",
            "--notes-file", notes, *files)
        run(*gh, "edit", tag, *repo, "--draft=false", "--latest")
        sources = [f"https://github.com/{REPO}/releases"]
        if CNB:
            cnb_request("PATCH", endpoint, dict(draft=False, make_latest="true"))
            sources.append(f"https://cnb.cool/{CNB}/-/releases")
        for source in sources:
            for file in files:
                route = "latest/download" if file.name == "update.json" else f"download/{tag}"
                url = f"{source}/{route}/{file.name}"
                dest = Path(tmp) / ("public-" + file.name)
                run("curl.exe" if os.name == "nt" else "curl", "-q", "--proto", "=https", "-fsSL",
                    "--retry", "3", "--max-time", "180", "-o", dest, url)
                require(dest.read_bytes() == file.read_bytes(), f"已发布，公开附件校验失败 {url}")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    mode = parser.add_mutually_exclusive_group()
    mode.add_argument("--publish", action="store_true", help="构建并发布已有远端标签")
    mode.add_argument("--inspect", type=Path, metavar="APK", help="仅用已有正式包在本地生成附件")
    args = parser.parse_args()
    apk = args.inspect
    if not apk:
        if args.publish:
            if CNB:
                cnb_token()
            require(not run("git", "status", "--porcelain", capture=True), "发布需要干净工作区")
            require(shutil.which("curl.exe" if os.name == "nt" else "curl"), "缺少 curl")
        require(os.getenv("LIFT_KEYSTORE") and os.getenv("LIFT_STORE_PASSWORD"), "请配置正式签名环境变量")
        run(sys.executable, "tools/generate.py", "--check")
        run(ANDROID / ("gradlew.bat" if os.name == "nt" else "gradlew"), "--no-daemon",
            ":app:assembleRelease", ":app:testDebugUnitTest", ":app:lintRelease", ":app:lintDebug", cwd=ANDROID)
        apk = ANDROID / "app/build/outputs/apk/release/app-release.apk"
    data, files = stage(apk.resolve())
    if args.publish:
        publish(data, files)


if __name__ == "__main__":
    main()
