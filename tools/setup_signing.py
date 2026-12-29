"""이 컴퓨터의 디버그 빌드를 늘 같은 키로 서명하게 한다. 컴퓨터마다 한 번만 돌리면 된다.

    python tools/setup_signing.py            내 GitHub 계정의 비공개 저장소 jks에서 받는다
    python tools/setup_signing.py 계정/저장소

키를 프로젝트 루트에 두고 debug-keystore.properties를 만든다. 둘 다 .gitignore에 있어 커밋되지 않는다.
스토어용 키(keystore.properties)는 다른 키이고, 이 스크립트는 건드리지 않는다.
이 저장소는 공개이므로 키와 비밀번호는 어떤 형태로도 여기에 올리지 않는다.

필요한 것: gh(로그인된 상태), keytool(JDK에 들어 있다)
"""
import json
import os
import re
import shutil
import subprocess
import sys
from pathlib import Path
from urllib.parse import quote

ROOT = Path(__file__).resolve().parent.parent
RAW = "Accept: application/vnd.github.raw"


def gh(*args):
    try:
        return subprocess.run(["gh", "api", *args], check=True, capture_output=True).stdout
    except FileNotFoundError:
        sys.exit("gh가 없습니다. https://cli.github.com 에서 설치한 뒤 gh auth login 을 하세요")
    except subprocess.CalledProcessError as e:
        sys.exit("GitHub에서 받지 못했습니다: " + e.stderr.decode("utf-8", "replace").strip())


def keytool():
    home = os.environ.get("JAVA_HOME")
    found = (home and shutil.which("keytool", path=str(Path(home) / "bin"))) or shutil.which("keytool")
    return found or sys.exit("keytool이 없습니다. JAVA_HOME을 JDK 폴더로 맞추세요")


def candidates(raw):
    """비밀번호 메모에서 비밀번호일 만한 글자들. "비밀번호: xxx"처럼 적혀 있어도 찾는다"""
    for encoding in ("utf-8-sig", "cp949", "utf-16"):
        try:
            text = raw.decode(encoding)
            break
        except UnicodeDecodeError:
            continue
    else:
        sys.exit("비밀번호 파일을 읽을 수 없는 형식입니다")
    seen = []
    for line in map(str.strip, text.splitlines()):
        for word in [line, *re.split(r"[:=]\s*", line, maxsplit=1)[1:], *line.split()]:
            word = word.strip().strip("\"'")
            if len(word) >= 6 and word not in seen:
                seen.append(word)
    return seen


def alias_for(tool, store, password):
    """비밀번호가 맞으면 키 별칭, 틀리면 None. 비밀번호는 명령줄에 남지 않게 환경 변수로 넘긴다"""
    done = subprocess.run(
        [tool, "-J-Duser.language=en", "-list", "-v", "-keystore", str(store), "-storepass:env", "DN_STORE_PASS"],
        env={**os.environ, "DN_STORE_PASS": password}, capture_output=True)
    found = re.search(rb"Alias name: (.+)", done.stdout)
    return found.group(1).decode("utf-8", "replace").strip() if done.returncode == 0 and found else None


def escape(value):
    """.properties 형식. 역슬래시와 한글이 있어도 Gradle이 같은 글자로 읽는다"""
    return "".join("\\\\" if c == "\\" else c if 32 < ord(c) < 127 else f"\\u{ord(c):04x}" for c in value)


def write_private(path, data):
    path.unlink(missing_ok=True)
    with os.fdopen(os.open(path, os.O_WRONLY | os.O_CREAT | os.O_EXCL | getattr(os, "O_BINARY", 0), 0o600), "wb") as f:
        f.write(data)


def main():
    props = ROOT / "debug-keystore.properties"
    if props.exists():
        sys.exit("debug-keystore.properties가 이미 있습니다. 다시 받으려면 그 파일을 지우고 돌리세요")
    tool = keytool()
    repo = sys.argv[1] if len(sys.argv) > 1 else gh("user", "-q", ".login").decode().strip() + "/jks"
    names = [f["name"] for f in json.loads(gh(f"repos/{repo}/contents"))]
    stores = [n for n in names if n.endswith(".jks")]
    notes = [n for n in names if "비밀번호" in n and n.endswith(".txt")]
    if len(stores) != 1 or len(notes) != 1:
        sys.exit(f"{repo}에 .jks 파일과 비밀번호 .txt 파일이 하나씩 있어야 합니다")

    store = ROOT / stores[0]
    if store.exists():
        sys.exit(f"{store.name}이 이미 있습니다. 확인하고 지운 뒤 다시 돌리세요")
    write_private(store, gh(f"repos/{repo}/contents/{quote(stores[0])}", "-H", RAW))
    for password in candidates(gh(f"repos/{repo}/contents/{quote(notes[0])}", "-H", RAW)):
        alias = alias_for(tool, store, password)
        if alias:
            break
    else:
        store.unlink()
        sys.exit("비밀번호 파일의 어떤 글자로도 키가 열리지 않습니다")

    values = {"storeFile": store.name, "storePassword": password, "keyAlias": alias, "keyPassword": password}
    write_private(props, "".join(f"{k}={escape(v)}\n" for k, v in values.items()).encode("ascii"))
    print(f"준비됐습니다. 이제 디버그 빌드가 {store.name}로 서명됩니다")


if __name__ == "__main__":
    main()
