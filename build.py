#!/usr/bin/env python3
"""Build with Python 3 and Java 17; downloads pinned build dependencies."""
import argparse, os, pathlib, re, shutil, subprocess, tempfile, urllib.request, zipfile
parser=argparse.ArgumentParser()
mode=parser.add_mutually_exclusive_group()
mode.add_argument("--unsigned",action="store_true",help="Compile without signing")
mode.add_argument("--debug",action="store_true",help="Use the public development certificate")
parser.add_argument("--android-jar", type=pathlib.Path,
                    help="Android platform android.jar (API 33 or newer)")
args=parser.parse_args()
ROOT=pathlib.Path(__file__).resolve().parent
VERSION=re.search(r"versionName:\s*(\S+)",(ROOT/'package/apktool.yml').read_text()).group(1)
android_jar = args.android_jar
if android_jar is None:
 sdk = os.environ.get('ANDROID_HOME') or os.environ.get('ANDROID_SDK_ROOT')
 if sdk:
  android_jar = pathlib.Path(sdk) / 'platforms' / 'android-36' / 'android.jar'
if android_jar is None or not android_jar.is_file():
 parser.error('Pass --android-jar with an installed Android SDK platform (API 33 or newer)')
android_jar = android_jar.resolve()
if not args.unsigned and not args.debug:
 if not os.environ.get('FLOW_KEYSTORE') or not os.environ.get('FLOW_KEYSTORE_PASSWORD_FILE'):
  parser.error('Release signing needs FLOW_KEYSTORE and FLOW_KEYSTORE_PASSWORD_FILE; use --unsigned or --debug for development')
TOOLS=ROOT/'tools';TOOLS.mkdir(exist_ok=True)
URLS={
 'xposed.aar':'https://repo.maven.apache.org/maven2/io/github/libxposed/api/102.0.0/api-102.0.0.aar',
 'r8.jar':'https://dl.google.com/dl/android/maven2/com/android/tools/r8/8.7.18/r8-8.7.18.jar',
 'apktool.jar':'https://github.com/iBotPeaches/Apktool/releases/download/v2.12.1/apktool_2.12.1.jar',
 'signer.jar':'https://github.com/patrickfav/uber-apk-signer/releases/download/v1.3.0/uber-apk-signer-1.3.0.jar'}
for n,url in URLS.items():
 p=TOOLS/n
 if not p.exists():
  print('Downloading',n,flush=True)
  p.write_bytes(urllib.request.urlopen(url,timeout=120).read())
with zipfile.ZipFile(TOOLS/'xposed.aar') as z:(TOOLS/'xposed.jar').write_bytes(z.read('classes.jar'))
cp=os.pathsep.join((str(android_jar),str(TOOLS/'xposed.jar')))
def run(*args):subprocess.run([str(x) for x in args],cwd=ROOT,check=True)

# Keep compiler output, DEX and the source archive private to this build.
# Apktool's native aapt2 also needs an ASCII staging path on Windows.
with tempfile.TemporaryDirectory(prefix='chatgpt-flow-') as tmp:
 stage = pathlib.Path(tmp)
 classes = stage / 'classes'
 classes.mkdir()
 test_dir = stage / 'tests'
 test_dir.mkdir()
 jar = stage / 'classes.jar'
 package = stage / 'package'
 unsigned = stage / 'unsigned.apk'
 signed = stage / 'signed'
 run('java',ROOT/'Compile.java','-source','8','-target','8','-encoding','UTF-8','-cp',cp,'-d',classes,*sorted((ROOT/'src').rglob('*.java')))
 test_cp=os.pathsep.join((str(classes),cp))
 run('java',ROOT/'Compile.java','-source','8','-target','8','-encoding','UTF-8','-cp',test_cp,'-d',test_dir,*sorted((ROOT/'tests').glob('*.java')))
 run_cp=os.pathsep.join((str(test_dir),str(classes)))
 for test_name in ('PaletteTest','GlassPolicyTest','RenderSessionTest','FooterGradientRegistryTest','FooterFrostedGeometryTest','ConfigBackupTest','ComposerTypingEffectsTest','SidebarAndWallpaperCacheTest','I18nTest','TabBarDragStateTest','FramePacerTest'):
  pkg_m=re.search(r'^\s*package\s+([\w.]+)\s*;',(ROOT/'tests'/f'{test_name}.java').read_text(encoding='utf-8'),re.M)
  run('java','-cp',run_cp,f'{pkg_m.group(1)}.{test_name}' if pkg_m else test_name)

 with zipfile.ZipFile(jar,'w') as z:
  for p in sorted(classes.rglob('*.class')):z.write(p,p.relative_to(classes))
 # Ignore outputs from older in-place builds, including any stale secondary DEX.
 shutil.copytree(ROOT / 'package', package,
                 ignore=shutil.ignore_patterns('build', 'dist', 'classes*.dex', 'module-source.zip'))
 run('java','-cp',TOOLS/'r8.jar','com.android.tools.r8.D8','--min-api','32','--lib',android_jar,'--classpath',TOOLS/'xposed.jar','--output',package,jar)
 assets=package/'assets';assets.mkdir(exist_ok=True)
 with zipfile.ZipFile(assets/'module-source.zip','w',zipfile.ZIP_DEFLATED) as z:
  selected=[ROOT/n for n in ['Compile.java','build.py','README.md','CHANGELOG.md','LICENSE','.gitignore','package/AndroidManifest.xml','package/apktool.yml']]
  for folder in ['src','tests','docs','package/res','package/unknown']:
   selected.extend(p for p in (ROOT/folder).rglob('*') if p.is_file())
  for p in sorted(set(selected)):
   rel = p.relative_to(ROOT)
   if rel.parts[:2] == ('docs','images'):continue
   if p.is_file():z.write(p,rel)
 run('java', '-jar', TOOLS / 'apktool.jar', 'b', package, '-o', unsigned)
 if args.unsigned:
  output = ROOT / 'unsigned.apk'
  shutil.copyfile(unsigned, output)
  print('Unsigned APK:', output)
  raise SystemExit(0)

 sign = ['java', '-jar', str(TOOLS / 'signer.jar'), '-a', str(unsigned), '-o', str(signed)]
 if not args.debug:
  password = pathlib.Path(os.environ['FLOW_KEYSTORE_PASSWORD_FILE']).read_text().strip()
  sign.extend(['--ks', os.environ['FLOW_KEYSTORE'], '--ksAlias', os.environ.get('FLOW_KEY_ALIAS','chatgptflow'),
               '--ksPass', password, '--ksKeyPass', password])
 if subprocess.run(sign, cwd=stage).returncode:
  raise SystemExit('APK signing failed')
 candidates = list(signed.glob('unsigned-aligned-*.apk'))
 if len(candidates) != 1:
  raise SystemExit('Missing unique signed APK')
 with zipfile.ZipFile(candidates[0]) as z:
  if z.testzip() is not None:
   raise SystemExit('APK integrity check failed')
 signed_dir = ROOT / 'dist' / VERSION
 signed_dir.mkdir(parents=True, exist_ok=True)
 output = signed_dir / ('ChatGPT-Flow-' + VERSION + ('-debug' if args.debug else '') + '.apk')
 shutil.copyfile(candidates[0], output)
 print('Signed APK:', output)
