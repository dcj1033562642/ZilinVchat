"""Offline checks: Python 3.9+, JDK 17+; no device writes."""
import argparse, os, shutil, subprocess, tempfile, zipfile
from pathlib import Path
ROOT=Path(__file__).resolve().parents[1]
PKG='io.github.zilinhero.zilinvchat'
SRC=ROOT/'app/src/main/java'/PKG.replace('.','/')
CORE='WeChatBuildFingerprint WeChatCompatibility ChatListCompatibility PlaybackCompatibility ReadAllCompatibility TypingCompatibility TypingDexFinder VoiceCompatibility AntiRevokeCompatibility AntiRevokeDexFinder ChatExportCompatibility PriorityChatCompatibility ChatExportFileName ChatExportFilter ChatExportFormatter ChatExportSourceGuard PriorityChatClock ReadAllDbCandidates'.split()
TESTS='WeChatCompatibilitySelfTest AntiRevokeCompatibilitySelfTest TypingCompatibilitySelfTest ChatExportFileNameSelfTest ChatExportFilterSelfTest ChatExportFormatterSelfTest ChatExportSourceGuardSelfTest PriorityChatClockSelfTest CnPhase5aSelfTest'.split()
def jdk(name):
    p=Path(os.environ.get('JAVA_HOME',''))/'bin'/(name+('.exe' if os.name=='nt' else ''))
    return str(p) if os.environ.get('JAVA_HOME') and p.is_file() else name
def apks(source,dest):
    p=Path(source).resolve(strict=True)
    if p.is_dir(): files=sorted(p.glob('*.apk'))
    elif p.suffix.lower()=='.apk': return [p]
    else:
        dest.mkdir(); files=[]
        with zipfile.ZipFile(p) as z:
            for e in z.infolist():
                name=Path(e.filename.replace('\\','/')).name
                if e.is_dir() or not name.lower().endswith('.apk'): continue
                out=dest/name
                with z.open(e) as i,out.open('xb') as o: shutil.copyfileobj(i,o)
                files.append(out)
    base=[p for p in files if p.name=='base.apk']
    if len(base)!=1: raise ValueError('Exactly one base.apk required')
    return base+[p for p in files if p!=base[0]]
def main():
    p=argparse.ArgumentParser(description=__doc__); s=p.add_subparsers(dest='mode',required=True)
    s.add_parser('fingerprint').add_argument('sample')
    t=s.add_parser('test'); t.add_argument('old'); t.add_argument('new'); t.add_argument('cn',nargs='?'); s.add_parser('cn-phase5a').add_argument('sample'); a=p.parse_args()
    with tempfile.TemporaryDirectory(prefix='zilin-compat-') as tmp:
        w=Path(tmp); c=w/'classes'; c.mkdir()
        subprocess.run([jdk('javac'),'--release','17','-encoding','UTF-8','-d',str(c)]+[str(SRC/(n+'.java')) for n in CORE]+[str(ROOT/'tools'/(n+'.java')) for n in TESTS+['BuildFingerprintCli','ReadAllDbCandidatesSelfTest']],check=True)
        def run(name,*args): subprocess.run([jdk('java'),'-Xmx2g','-cp',str(c),PKG+'.'+name,*map(str,args)],check=True)
        if a.mode=='fingerprint': run('BuildFingerprintCli',*apks(a.sample,w/'sample'))
        elif a.mode=='cn-phase5a':
            sample=apks(a.sample,w/'cn'); run('BuildFingerprintCli',*sample); run('CnPhase5aSelfTest',*sample); run('ReadAllDbCandidatesSelfTest')
        else:
            old=apks(a.old,w/'old'); new=apks(a.new,w/'new')
            for sample in (old,new): run('BuildFingerprintCli',*sample)
            for n in TESTS[:-1]:
                run(n,old[0],new[0]) if n in TESTS[:3] else run(n)
            if a.cn: run('CnPhase5aSelfTest',*apks(a.cn,w/'cn'))
            run('ReadAllDbCandidatesSelfTest'); print('All JDK checks passed. Android build/device tests are separate.')
if __name__=='__main__': main()
