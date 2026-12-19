"""Run only on the dedicated project-owned Android emulator. Uses synthetic content."""
import os, pathlib, secrets, subprocess, re, time, xml.etree.ElementTree as ET

adb=[os.environ["ANDROID_HOME"]+"/platform-tools/adb","-s","emulator-5584"]
def run(*args):
    return subprocess.check_output([*adb,*args],timeout=60).decode()
def shell(*args):
    return run("shell",*args)
avd=pathlib.Path(".local/avd/AlertsTrial.ini")
if (run("emu","avd","name").splitlines()[0]!="AlertsTrial" or
    "path="+str(avd.resolve().with_suffix(".avd")) not in avd.read_text().splitlines()):
    raise RuntimeError("Dedicated AlertsTrial emulator required")
def find(label,tap=False,partial=False):
    shell("uiautomator","dump","/sdcard/connect-view.xml")
    for n in ET.fromstring(shell("cat","/sdcard/connect-view.xml")).iter("node"):
        if label==n.attrib["text"] or (partial and label in n.attrib["text"]):
            if tap:
                x,y,r,b=map(int,re.findall("[0-9]+",n.attrib["bounds"]))
                shell("input","tap",str((x+r)//2),str((y+b)//2))
                time.sleep(1)
            return
    print([n.attrib["text"][:60] for n in ET.fromstring(shell("cat","/sdcard/connect-view.xml")).iter("node") if n.attrib.get("text")])
    raise RuntimeError("Missing "+label)
def type_into(label,value):
    find(label,True,partial=True)
    shell("input","text",value)
    time.sleep(.4)
    if "mInputShown=true" in shell("dumpsys","input_method"):
        shell("input","keyevent","KEYCODE_BACK")
        time.sleep(.5)
def country(name,code):
    find("Change",True)
    find("All countries")
    type_into("Search country or code",code)
    find(name,True)
def launch():
    shell("am","start","-W","-n","org.balanceproof.connect/proof.connect.MainActivity")
    time.sleep(1)
pin=str(secrets.randbelow(899999)+100000)
if "set to" not in shell("locksettings","set-pin",pin).lower():
    raise RuntimeError("Fresh project emulator required")
def unlock():
    time.sleep(1)
    shell("input","text",pin)
    shell("input","keyevent","KEYCODE_ENTER")
    time.sleep(2)
try:
    launch()
    country("India","IN")
    find("Create local profile",True)
    unlock()
    find("Choose a bank")
    find("State Bank of India")
    country("United Kingdom","GB")
    find("Barclays")
    assert "State Bank of India" not in shell("cat","/sdcard/connect-view.xml")
    find("Barclays",True)
    find("Sort code",partial=True)
    find("Back",True)
    country("India","IN")
    type_into("Bank name or IFSC","sbin0abc123")
    find("State Bank of India",True)
    find("SBIN0ABC123",partial=True)
    find("Back",True)
    find("Other bank",True,partial=True)
    type_into("IFSC code","hdfc0abc123")
    find("HDFC Bank",partial=True)
    find("Save bank",True)
    find("Add balance",True)
    type_into("Test balance","123.45")
    find("Save balance",True)
    find("INR 123.45")
    find("Back",True)
    find("View history",True)
    find("INR 123.45")
    find("Remove bank and history",True)
    find("Erase from phone",True)
    print("PASS country switch, UK sort code, IFSC suggestion, manual entry and removal")
    find("Choose a bank",True)
    find("Test connections",True)
    if os.getenv("DAYBOOK_ONLINE_TEST")=="1":
        find("SimpleFIN  ·  Online USD",True)
        find("Fetch sample balance",True)
        time.sleep(8)
        find("Sample checking balance")
        print("PASS SimpleFIN sample checking balance")
    else:
        find("Practice bank  ·  Offline GBP",True)
        find("Start demo",True)
    find("Daily logging on")
    find("View history",True)
    find("Refresh balance",True)
    if os.getenv("DAYBOOK_ONLINE_TEST")=="1":
        time.sleep(4)
        find("Saved days  ·  1")
        assert "Could not validate" not in shell("cat","/sdcard/connect-view.xml")
    else:
        find("Saved days  ·  1")
    shell("input","keyevent","KEYCODE_HOME")
    time.sleep(2)
    launch()
    find("Unlock",True)
    unlock()
    find("🇮🇳  India  ·  Test accounts only")
    find("View history")
    print("PASS region, device credential, profile, account selection, refresh, single daily result, re-lock and unlock")
    find("Profile",True)
    find("Delete profile and all records",True)
    find("Erase from phone",True)
    find("Create local profile")
    print("PASS local profile deletion")
finally:
    if "cleared" not in shell("locksettings","clear","--old",pin).lower():
        raise RuntimeError("Check the dedicated emulator screen lock")
