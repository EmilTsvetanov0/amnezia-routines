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

manifest = ET.parse(apk / "AndroidManifest.xml")
app = manifest.find("application")
launcher = app.find(f"activity[@{name}='org.amnezia.vpn.AmneziaActivity']")
if launcher is None or launcher.find(f"meta-data[@{name}='android.app.shortcuts']") is not None:
    sys.exit("Upstream launcher or shortcuts changed")

mod = ET.parse(source / "AndroidManifest.xml").find("application")
launcher.append(mod.find(f"activity/meta-data[@{name}='android.app.shortcuts']"))
app.append(mod.find(f"activity[@{name}='.RoutineActivity']"))
manifest.write(apk / "AndroidManifest.xml", encoding="utf-8", xml_declaration=True)
for file in (source / "res").glob("*/vpn_shortcuts.xml"):
    shutil.copy(file, apk / file.relative_to(source))

methods = set()
current = None
for line in sys.stdin:
    if "Class descriptor" in line:
        current = line.split("'")[1]
    elif current and current.startswith("Lorg/amnezia/vpn/") and re.match(r"\s+name\s+:", line):
        method = line.split("'")[1]
        signature = next(sys.stdin).split("'")[1]
        methods.add((current.split("/")[-1], method, signature))

required = {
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
