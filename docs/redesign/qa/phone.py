"""Debug UI smoke captures. Only interacts with a separately named QA emulator."""
import os, re, shlex, struct, subprocess, sys, time
from pathlib import Path
from xml.etree import ElementTree

app = 'in.bluetext.dualcalculator'
root = Path(__file__).resolve().parents[3]
shots = Path(os.environ.get('DC_SHOTS', root/'app/build/console-qa'))
serial = os.environ.get('DC_EMULATOR', 'emulator-5582')
sdk = Path(os.environ.get('ANDROID_HOME', Path.home()/'Library/Android/sdk'))
adb = [str(sdk/'platform-tools/adb'), '-s', serial]


def raw(*args):
    return subprocess.check_output(adb + [str(a) for a in args], timeout=45)


def check():
    if not serial.startswith('emulator-') or raw('emu', 'avd', 'name').splitlines()[0].strip() != b'DCConsoleQA':
        raise RuntimeError('Use a disposable emulator named DCConsoleQA.')


def sh(*args):
    return raw('shell', shlex.join(list(map(str, args)))).decode().strip()


def foreground():
    focus = raw('shell', 'dumpsys window | grep mCurrentFocus').decode()
    if 'VaultActivity' in focus or app not in focus:
        raise RuntimeError('Not a public DualCalculator screen')
    return focus


def snap(name):
    foreground()
    image = raw('exec-out', 'screencap', '-p')
    if image[:8] != b'\x89PNG\r\n\x1a\n' or len(image) < 8000:
        raise RuntimeError('Blank or invalid screen')
    target = shots/(name+'.png')
    target.parent.mkdir(exist_ok=True, parents=True)
    target.write_bytes(image)
    print(name, struct.unpack('>II', image[16:24]), flush=True)


def tap(x, y, delay=.36):
    sh('input', 'tap', int(x), int(y))
    time.sleep(delay)


def swipe(x, y, xx, yy, ms=300, delay=.38):
    sh('input', 'swipe', int(x), int(y), int(xx), int(yy), ms)
    time.sleep(delay)


def key(k):
    sh('input', 'keyevent', k)
    time.sleep(.4)


class Node:
    def __init__(self, el):
        self.text = el.get('text') or el.get('content-desc', '')
        self.edit = el.get('class', '').endswith('EditText')
        self.enabled = el.get('enabled') == 'true'
        self.clickable = el.get('clickable') == 'true'
        self.l, self.t, self.r, self.b = map(int, re.findall(r'-?\d+', el.get('bounds')))
        self.x, self.y = (self.l+self.r)//2, (self.t+self.b)//2

    def click(self, delay=.48):
        if not self.enabled or self.text in ('Test Ad', 'Install', 'AdChoices'):
            raise RuntimeError('Not a game control')
        tap(self.x, self.y, delay)


def ui(system=False):
    if not system:
        foreground()
    dst = '/data/local/tmp/dc-game-ui.xml'
    if 'dumped to' not in sh('uiautomator', 'dump', dst):
        raise RuntimeError('View hierarchy did not settle')
    tree = ElementTree.fromstring(raw('exec-out', 'cat', dst))
    return [Node(n) for n in tree.iter('node') if n.get('password') != 'true']


def describe(nodes):
    return ' | '.join(f'{n.text[:52]}@{n.x},{n.y}' for n in nodes if n.text or n.edit)


def find(nodes, pattern, required=True):
    for n in nodes:
        if (pattern(n) if callable(pattern) else re.search(pattern, n.text, re.I)):
            return n
    if required:
        raise LookupError(f'{pattern}: {describe(nodes)[:550]}')


def install():
    check()
    apk = root/'app/build/outputs/apk/debug/app-debug.apk'
    print(raw('install', '-r', '-t', apk).decode().strip())


def launch():
    check()
    sh('am', 'force-stop', app)
    sh('am', 'start', '-W', '-n', app+'/.MainActivity')
    time.sleep(1.1)


def hub():
    launch()
    find(ui(), '^Games$').click(1.35)
    if 'GamesActivity' not in foreground():
        raise RuntimeError('Hub did not launch')


def game(title, wait=.75):
    n = ui()
    if not find(n, '^Library$', False):
        hub()
        n = ui()
    find(n, '^Library$').click(.58)
    field = find(ui(), lambda a: a.edit)
    field.click(.22)
    sh('input', 'keycombination', 113, 29)
    key('DEL')
    term = title.split(' & ')[0].replace(' ', '%s')
    sh('input', 'text', term)
    key('ENTER')
    if b'mInputShown=true' in raw('shell', 'dumpsys input_method | grep mInputShown'):
        key('BACK')
    n = ui()
    find(n, lambda a: a.text.casefold() == title.casefold() and not a.edit and a.y > 340).click(wait)
    if 'GamesActivity' not in foreground():
        raise RuntimeError('Game did not launch')


def start(delay=.6):
    find(ui(), r'Start\s+Game|^Start$|Resume$').click(delay)


if __name__ == '__main__':
    check()
    for arg in sys.argv[1:]:
        cmd, _, v = arg.partition(':')
        if cmd == 'install': install()
        elif cmd == 'launch': launch()
        elif cmd == 'hub': hub()
        elif cmd == 'game': game(v)
        elif cmd == 'start': start(float(v or '.6'))
        elif cmd == 'tap': tap(*map(int, v.split(',')))
        elif cmd == 'swipe': swipe(*map(int, v.split(',')))
        elif cmd == 'click': find(ui(), v).click()
        elif cmd == 'key': key(v)
        elif cmd == 'type': sh('input', 'text', v.replace(' ', '%s'))
        elif cmd == 'wait': time.sleep(float(v))
        elif cmd == 'show': print(describe(ui()))
        elif cmd == 'snap': snap(v)
        else: raise ValueError(cmd)
