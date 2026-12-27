import os,subprocess as sp,zipfile,pathlib,secrets,shutil
from pathlib import Path
os.chdir(Path(__file__).resolve().parent)
t=Path('../tools');bt=t/'android-15';sdk=t/'android-34/android.jar'
j=Path(os.environ.get('JAVA_HOME',r'C:/Program Files/Java/jdk-25.0.4.1'))/'bin'
libs=list(Path('libs').glob('*.jar'))
b=Path('build/release-1.0-24');c=b/'classes'
c.mkdir(parents=True,exist_ok=True)
def run(*a):sp.run(list(map(str,a)),check=True)
run(j/'javac.exe','-encoding','UTF-8','--release','11','-classpath',os.pathsep.join(map(str,[sdk]+libs)),'-d',c,*Path('src').glob('*.java'))
run(j/'java.exe','-cp',bt/'lib/d8.jar','com.android.tools.r8.D8','--min-api','34','--lib',sdk,'--output',b,*libs,*c.rglob('*.class'))
run(bt/'aapt2.exe','compile','--dir','res','-o',b/'res.zip')
run(bt/'aapt2.exe','link','-I',sdk,'--manifest','AndroidManifest.xml','-o',b/'raw.apk',b/'res.zip')
with zipfile.ZipFile(b/'raw.apk','a') as z:
 for dex in b.glob('classes*.dex'):z.write(dex,dex.name)
 with zipfile.ZipFile('libs/conscrypt-android-2.5.3.aar') as aar:
  for name in aar.namelist():
   if name.startswith('jni/') and name.endswith('.so'):z.writestr('lib/'+name[4:],aar.read(name),zipfile.ZIP_DEFLATED)
run(bt/'zipalign.exe','-f','4',b/'raw.apk',b/'aligned.apk')
key=Path(os.environ['LOCALAPPDATA'])/'PasskeySwitchSigning'
key.mkdir(exist_ok=True)
if not (key/'key.p12').exists():
 (key/'pwd').write_text(secrets.token_hex(24))
 run(j/'keytool.exe','-genkeypair','-keystore',key/'key.p12','-storepass:file',key/'pwd','-alias','app','-keyalg','RSA','-keysize',3072,'-validity',10000,'-dname','CN=Local Passkey Switch')
sign=[j/'java.exe','-jar',bt/'lib/apksigner.jar']
run(*sign,'sign','--ks',key/'key.p12','--ks-pass','file:'+str(key/'pwd'),'--out','星钥猫-V1.0-build24.apk',b/'aligned.apk')
run(*sign,'verify','--verbose','--print-certs','星钥猫-V1.0-build24.apk')
run(bt/'aapt2.exe','dump','permissions','星钥猫-V1.0-build24.apk')
