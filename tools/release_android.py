"""Build and stage Lift Android. Only --publish writes to GitHub."""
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

ROOT = Path(__file__).resolve().parents[1]
ANDROID = ROOT / "android"
REPO = "iamshen/Lift"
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
        run(*gh, "create", tag, *repo, "--verify-tag", "--draft", "--title", f"轻提 Lift {version}",
            "--notes-file", notes, *files)
        run(*gh, "edit", tag, *repo, "--draft=false", "--latest")
        for file in files:
            url = f"https://github.com/{REPO}/releases/latest/download/{file.name}"
            dest = Path(tmp) / ("public-" + file.name)
            run("curl.exe" if os.name == "nt" else "curl", "--proto", "=https", "-fsSL",
                "--retry", "3", "--max-time", "180", "-o", dest, url)
            require(dest.read_bytes() == file.read_bytes(), f"已发布，公开附件校验失败 {file.name}")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    mode = parser.add_mutually_exclusive_group()
    mode.add_argument("--publish", action="store_true", help="构建并发布已有远端标签")
    mode.add_argument("--inspect", type=Path, metavar="APK", help="仅用已有正式包在本地生成附件")
    args = parser.parse_args()
    apk = args.inspect
    if not apk:
        if args.publish:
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
