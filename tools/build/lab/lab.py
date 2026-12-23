#!/usr/bin/env python3
"""lab.py start <dir>: hidden, muted game that loads <dir>/build.json + build.bin, writes <dir>/screenshots, and reloads when they change. lab.py stop <dir> ends it and saves the world."""
import os, re, shutil, subprocess, sys
from pathlib import Path
H = Path(__file__).parent; D = Path(sys.argv[2]).resolve(); D.mkdir(parents=True, exist_ok=True)
if sys.argv[1] == 'stop': (D / 'quit').touch(); sys.exit()
# Borrows the dev game of an existing Fabric 1.21.1 project until this repository has its own mod build.
P = Path(os.environ['FABRIC_PROJECT']); S = P / '.git/lab'
J = Path(subprocess.check_output(['/usr/libexec/java_home', '-v', '21'], text=True).strip()) / 'bin'
cp = (S / 'clientRuntime.cp').read_text().splitlines(); out = D / 'classes'; run = D / 'run'
(D / 'quit').unlink(missing_ok=True); (D / 'done').unlink(missing_ok=True)
shutil.rmtree(out, ignore_errors=True); shutil.copytree(H / 'res', out); shutil.rmtree(run, ignore_errors=True); run.mkdir()
subprocess.run([J / 'javac', '-proc:none', '-nowarn', '--release', '21', '-d', out, '-cp', ':'.join(cp), *map(str, (H / 'src').rglob('*.java'))], check=True)
(run / 'options.txt').write_text('onboardAccessibility:false\npauseOnLostFocus:false\ntutorialStep:none\nsoundCategory_master:0.0\nenableVsync:false\nmaxFps:60\nrenderDistance:16\nsimulationDistance:5\nskipMultiplayerWarning:true\nao:true\n')
jar = re.search(r'fabric\.gameJarPath\.client=(.+)', (P / '.gradle/loom-cache/launch.cfg').read_text()).group(1)
p = subprocess.Popen([J / 'java', '-XstartOnFirstThread', '-Xmx2200m', *(S / 'jvm.args').read_text().splitlines(), f'-Dfabric.gameJarPath.client={jar}', f'-Dlab.dir={D}', '-Dlab.world=castle',
    '-cp', ':'.join(map(str, [out, *cp])), 'net.fabricmc.loader.impl.launch.knot.KnotClient', '--username', 'Dev', '--version', '1.21.1', '--accessToken', '0', '--assetIndex', '1.21.1-17',
    '--assetsDir', str(Path.home() / '.gradle/caches/fabric-loom/assets'), '--gameDir', str(run), '--width', '1600', '--height', '900'], cwd=run, stdout=open(D / 'log.txt', 'w'), stderr=subprocess.STDOUT)
print('pid', p.pid, flush=True); print('exit', p.wait())
