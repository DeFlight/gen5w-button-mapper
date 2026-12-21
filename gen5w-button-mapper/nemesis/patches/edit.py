#!/usr/bin/env python3
"""
Button Mapper's NEMESIS version: the edits to the car's CarPlay app (HKMC_DiPO) and Android
Auto app (HKMC_GPM), on a copy of the stock smali (porter deodex). Usage:
  edit.py <patched dir with HKMC_DiPO_smali and HKMC_GPM_smali>
Each edit only adds a call into Button Mapper's own classes (com.deflight.bm.Dipo / Aa). NEMESIS
refuses two packages that change the same method (LivePatch "Conflicts with"), so these stay off
the methods other projection packages change: NEMESIS's Enhanced Projection, and JMK AutoPlay HUD
0.6.4 (its packs change CarPlayService onCreate, onDestroy, onSession{Created,Started,Finalized,
Details}, onModeChanged, onScreenStarted, oniAPSendMessage and GalReceiverService onCreate/onDestroy;
issue #4). CarPlay's session start and end come from a listener (Dipo.created), not from edits.
"""
import re, sys

root = sys.argv[1]

def edit_method(path, sig, fn, prefix=False):
    s = open(path).read()
    pat = r'^\.method [^\n]*' + re.escape(sig) + (r'' if prefix else r'\n')
    hits = [m.start() for m in re.finditer(pat, s, re.M)]
    assert len(hits) == 1, (path, sig, len(hits))
    a = hits[0]; b = s.index('.end method', a)
    s = s[:a] + fn(s[a:b]) + s[b:]
    open(path, 'w').write(s)

def at_start(code):
    def f(m):
        lines = m.split('\n')
        i = next(k for k, l in enumerate(lines) if l.strip().startswith('.registers'))
        j = i + 1
        while j < len(lines):
            t = lines[j].strip()
            if t == '' or t.startswith(('.param', '.end param', '.prologue', '.annotation', '.end annotation', 'value =', '}', '"')):
                j += 1
                continue
            break
        return '\n'.join(lines[:j] + ['    ' + c for c in code] + [''] + lines[j:])
    return f

def before_returns(code, ret='return-void'):
    def f(m):
        assert m.count('    ' + ret + '\n') >= 1, ret
        return m.replace('    ' + ret + '\n', ''.join('    ' + c + '\n' for c in code) + '\n    ' + ret + '\n')
    return f

D = root + '/HKMC_DiPO_smali/com/daudio/app/dipo/telechips/CarPlayService.smali'
call = lambda m: ['move-object/from16 v0, p0', 'invoke-static {v0}, Lcom/deflight/bm/' + m + '(Ljava/lang/Object;)V']
# registerIntentFilter(): private, called once, from onCreate
edit_method(D, 'registerIntentFilter()V', before_returns(call('Dipo;->created')))
# CarPlay's Home and Back buttons and the Play/Pause toggle, declared to the phone at connection
# (the HMG-API version changes createCarPlay's arguments 24, 26 and 27 in a hook): e.b.l(), the
# one caller, passes PlayPause and false, false there; it passes PlayOrPause and true, true instead.
# (createCarPlay itself holds 0x7fffffff constants that LivePatch would take for resource ids.)
def hid(m):
    for a, b in (('sget-object v26, Lcom/daudio/app/dipo/telechips/CarPlayPlaybackConfig;->PlayPause:',
                  'sget-object v26, Lcom/daudio/app/dipo/telechips/CarPlayPlaybackConfig;->PlayOrPause:'),
                 ('const/16 v28, 0x0\n', 'const/16 v28, 0x1\n'),
                 ('const/16 v29, 0x0\n', 'const/16 v29, 0x1\n')):
        assert m.count(a) == 1, a
        m = m.replace(a, b)
    assert 'createCarPlay(' in m
    return m
edit_method(root + '/HKMC_DiPO_smali/com/daudio/app/dipo/e/b.smali', 'l()Z', hid)

G = root + '/HKMC_GPM_smali/com/google/android/projection/'
edit_method(G + 'protocol/GalReceiver.smali', 'registerKeyCodes([I)V',
            at_start(['invoke-static {p1}, Lcom/deflight/bm/Aa;->keys([I)[I', 'move-result-object p1']))
edit_method(G + 'protocol/InputSource.smali', 'translateKeycode(I)I',
            before_returns(['invoke-static {p1}, Lcom/deflight/bm/Aa;->translate(I)I', 'move-result p1'], ret='return p1'))
S = G + 'service/GalReceiverService.smali'
edit_method(S, 'onConnected()V', at_start(call('Aa;->connected')))
edit_method(S, 'onDisconnected(IZI)V', at_start(call('Aa;->disconnected')))
print('edited')
