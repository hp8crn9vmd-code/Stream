import re, sys
src_root, root = sys.argv[1], sys.argv[2]
U = src_root + '/android/app/src/main/java/com/yegorkapomidorka/headswap/'
C = root + '/core/src/main/java/com/stream/carlife/'

def norm(t):
    t = re.sub(r'com\.yegorkapomidorka\.headswap\.aa\.', 'com.stream.carlife.types.', t)
    t = t.replace('com.yegorkapomidorka.headswap.R', 'com.stream.carlife.R')
    return t.replace('com.yegorkapomidorka.headswap', 'com.stream.carlife')

fail = 0
def check(name, ok):
    global fail
    print(('OK   ' if ok else 'FAIL ') + name)
    fail += 0 if ok else 1

# whole files: byte-identical after package/import mapping
for f in ['Protocol.kt', 'Proto.kt', 'Handshake.kt', 'ProtocolHandshake.kt',
          'link/StreamTransport.kt', 'link/CarTransport.kt', 'CrashLog.kt']:
    check(f, norm(open(U + f).read()) == open(C + f).read())

# AppLog: only the log tag / file name differ
a = norm(open(U + 'AppLog.kt').read())
a = a.replace('(тег Headswap), файл headswap-<timestamp>.log', '(тег Stream), файл stream-<timestamp>.log')
a = a.replace('const val TAG = "Headswap"', 'const val TAG = "Stream"').replace('"headswap-$stamp.log"', '"stream-$stamp.log"')
check('AppLog.kt', a == open(C + 'AppLog.kt').read())

# extracted types: every line after the header must appear verbatim, in order, in the source file
def body(path):
    lines = open(path).read().split('\n')
    return [l for l in lines if not l.startswith(('package ', 'import ')) and l.strip()]
def contained(sub, text):
    pos = 0
    for l in sub:
        i = text.find(l, pos)
        if i < 0: return False
        pos = i + len(l)
    return True
meta = open(U + 'aa/AaMeta.kt').read()
slices = {
    'types/NaviTurnInfo.kt': meta,
    'types/NaviField6.kt': meta,
    'types/CarlifeMediaInfo.kt': meta.replace('AaMeta.blobInfo(art)', 'BlobInfo.describe(art)'),
    'types/DrainMeter.kt': open(U + 'aa/VideoPacing.kt').read(),
    'types/FpsSetting.kt': open(U + 'aa/FpsSetting.kt').read(),
}
for f, text in slices.items():
    check(f, contained(body(C + f), text))
bi = [l.strip() for l in body(C + 'types/BlobInfo.kt')
      if l.strip() not in ('object BlobInfo {', '}', '/** Was AaMeta.blobInfo in headswap; body unchanged. */')]
bi = [l.replace('fun describe(', 'fun blobInfo(') for l in bi]
check('types/BlobInfo.kt', contained(bi, meta))

print(f'\n{fail} failure(s)')
sys.exit(1 if fail else 0)
