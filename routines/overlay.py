import os
import re
import shutil
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

apk = Path(sys.argv[1])
source = Path("client/android")
android = "http://schemas.android.com/apk/res/android"
ET.register_namespace("android", android)
name = f"{{{android}}}name"

revision = int(os.environ["MOD_REVISION"])
if not 1 <= revision <= 99:
    sys.exit("Expected a mod revision from 1 to 99")
config = apk / "apktool.yml"
metadata = config.read_text()
code = re.search(r"versionCode: (\d+)", metadata)[1]
version = re.search(r"versionName: ([\d.]+)", metadata)[1]
metadata = metadata.replace(f"versionCode: {code}", f"versionCode: {int(code) * 100 + revision}")
config.write_text(metadata.replace(f"versionName: {version}", f"versionName: {version}-r{revision}"))

manifest = ET.parse(apk / "AndroidManifest.xml")
app = manifest.find("application")
launcher = app.find(f"activity[@{name}='org.amnezia.vpn.AmneziaActivity']")
if launcher is None or launcher.find(f"meta-data[@{name}='android.app.shortcuts']") is not None:
    sys.exit("Upstream launcher or shortcuts changed")

mod = ET.parse(source / "AndroidManifest.xml").find("application")
provider = f"provider[@{name}='androidx.startup.InitializationProvider']"
startup = app.find(provider)
if startup is None:
    sys.exit("Upstream no longer includes AndroidX Startup")
startup.append(mod.find(f"{provider}/meta-data"))
app.append(mod.find(f"activity[@{name}='.RoutineActivity']"))
manifest.write(apk / "AndroidManifest.xml", encoding="utf-8", xml_declaration=True)
for file in (source / "res").glob("*/vpn_shortcuts.xml"):
    shutil.copy(file, apk / file.relative_to(source))

methods = set()
current = None
for line in sys.stdin:
    if "Class descriptor" in line:
        current = line.split("'")[1]
    elif current and current.startswith(("Lorg/amnezia/vpn/", "Landroidx/startup/")) and re.match(r"\s+name\s+:", line):
        method = line.split("'")[1]
        signature = next(sys.stdin).split("'")[1]
        methods.add((current.split("/")[-1], method, signature))

required = {
    ("Initializer;", "create", "(Landroid/content/Context;)Ljava/lang/Object;"),
    ("Initializer;", "dependencies", "()Ljava/util/List;"),
    ("VpnStateStore;", "getVpnState", "(Lkotlin/coroutines/Continuation;)Ljava/lang/Object;"),
    ("VpnState;", "getProtocolState", "()Lorg/amnezia/vpn/protocol/ProtocolState;"),
    ("VpnState;", "getServerName", "()Ljava/lang/String;"),
    ("VpnState;", "getVpnProto", "()Lorg/amnezia/vpn/VpnProto;"),
    ("VpnProto;", "getProcessName", "()Ljava/lang/String;"),
    ("VpnProto;", "getServiceClass", "()Ljava/lang/Class;"),
    ("AmneziaVpnService$Companion;", "isRunning", "(Landroid/content/Context;Ljava/lang/String;)Z"),
}
if required - methods:
    sys.exit(f"Upstream API changed: {required - methods}")
