#!/usr/bin/env python3
"""Windows-only, bounded AC11C external-reference qualification.

No Maven invocation or installation occurs. Installed Core JARs and implicit
working-directory entries are excluded; actual candidate classes and Plugin
dependencies are hashed before and after. Exact input/projection identities,
all original channel tolerances and event windows are preserved. The caller
owns affinity partitioning; only this tool's compile/probe children are bounded.
See tools/README-ac11c-engine-reference.md and the Core model/channel map.
"""
from pathlib import Path
import argparse,subprocess,hashlib,json,time,xml.etree.ElementTree as E,importlib.util,threading,shutil,base64,gzip
parser=argparse.ArgumentParser(description="Check proposed AC11C engine classes against the original pinned external reference without installing Core.")
parser.add_argument('--core-build',required=True,type=Path,help='isolated build containing ipss.core.lib/classes and ipss.core.test classes')
parser.add_argument('--core-manifest',required=True,type=Path,help='qualification JSON with compiled_classes relative SHA-256 entries')
parser.add_argument('--classpath-report',required=True,type=Path,help='existing Plugin Surefire XML with java.class.path')
parser.add_argument('--output',required=True,type=Path,help='new evidence directory; existing directories are rejected')
parser.add_argument('--processors',type=int,default=1,help='JVM processor budget; affinity is inherited from the caller')
parser.add_argument('--timeout-seconds',type=int,default=180,help='shared owned-process compile/probe deadline')
args=parser.parse_args()
if args.processors<=0 or args.timeout_seconds<=0:parser.error('processor and time budgets must be positive')
plugin=Path(__file__).resolve().parents[1];module=plugin/'ipss.test.plugin.core'
out=args.output.resolve();out.mkdir(parents=True,exist_ok=False);r=out;classes=out/'classes';classes.mkdir();h=lambda p:hashlib.sha256(p.read_bytes()).hexdigest()
review=json.loads(args.core_manifest.read_text());build=args.core_build.resolve()
assert all(h(build/p)==identity for p,identity in review['compiled_classes'].items())
prior=args.classpath_report.resolve()
cp=E.parse(prior).getroot().find("properties/property[@name='java.class.path']").get('value').split(';')
directories=[];jars=[];excluded=[]
for entry in cp:
 if not entry:
  excluded.append('empty implicit working-directory entry');continue
 p=Path(entry)
 if p.suffix.lower()=='.jar':
  if p.name.startswith(('ipss.core.lib-','ipss.core.test-')):excluded.append(entry)
  else:jars.append(entry)
 else:
  assert p.is_dir() and p.resolve().is_relative_to(plugin.resolve()),entry
  directories.append(entry)
prefix=[classes,build/'ipss.core.lib/classes',build/'ipss.core.test/classes',build/'ipss.core.test/test-classes']
runtime=';'.join(str(p).replace('\\','/') for p in prefix+directories+jars)
assert excluded and all(p.exists() for p in prefix)
source_dir=out/'source';source_dir.mkdir();sources=[source_dir/'Ac11cEngineExternalReferenceProbe.java'];shutil.copy2(module/'src/test/java/org/interpss/core/dstab/Ac11cEngineExternalReferenceProbe.java',sources[0])
reference_root=module/'src/test/java/org/interpss/core/dstab/reference'
for name in ['Ac11cFreshPowerWorldReference','EmbeddedTrajectoryReference']:
 p=source_dir/(name+'.java');shutil.copy2(reference_root/(name+'.java'),p);sources.append(p)
resource=module/'src/test/resources/ac11c-fresh-numeric.csv.b64';shutil.copy2(resource,classes/resource.name)
body=gzip.decompress(base64.b64decode(resource.read_bytes()));assert hashlib.sha256(body).hexdigest()=='e67e27eaa5db7a84c2a12cdf4d376cec5f52fd2fa17633fd38f7c49ef2a46360';assert len(body.splitlines())==2003
inputs=[*sources,resource,module/'testData/adpter/psse/v33/SMIB/SMIB_v33.raw',module/'testData/adpter/psse/v33/SMIB/SMIB_v33_genrou_ac11c.dyr']
source_ids={str(p):h(p) for p in inputs};runtime_ids={p:h(Path(p)) for p in jars}
# Directory manifests protect the exact Plugin bytecode/resources used by the loader and helpers.
directory_ids={str(p):h(p) for directory in directories for p in Path(directory).rglob('*') if p.is_file()}
(out/'identities-before.json').write_text(json.dumps({'core_head':review.get('head',review.get('export',{}).get('head')),'proposal_class_ids':review['compiled_classes'],'source_ids':source_ids,'runtime_jars':runtime_ids,'runtime_directories':directory_ids,'excluded_installed_core':excluded,'classpath':runtime},indent=2))
def quote(value):return '"'+str(value).replace('\\','/').replace('"','\\"')+'"'
javac_args=out/'javac.args';javac_args.write_text('\n'.join(['-encoding','UTF-8','-cp',quote(runtime),'-d',quote(classes),*[quote(p) for p in sources]])+'\n')
java_args=out/'java.args';java_args.write_text('\n'.join(['-Xmx2g','-XX:ActiveProcessorCount='+str(args.processors),'-cp',quote(runtime),'org.interpss.core.dstab.Ac11cEngineExternalReferenceProbe',quote(module),quote(out)])+'\n')
helper=Path(__file__).with_name('run_bounded.py');spec=importlib.util.spec_from_file_location('bounded',helper);bounded=importlib.util.module_from_spec(spec);spec.loader.exec_module(bounded)
owned_start=time.time()
def execute(command,label,seconds):
 job=bounded.WindowsJob();start=time.time();process=subprocess.Popen(command,cwd=out,stdout=subprocess.PIPE,stderr=subprocess.STDOUT);job.assign(process);chunks=bytearray();violations=[];lock=threading.Lock()
 def close():
  with lock:job.close()
 def consume():
  while True:
   chunk=process.stdout.read(65536)
   if not chunk:return
   if len(chunks)+len(chunk)>16*1024**2:violations.append('16MiB cap');close();return
   chunks.extend(chunk)
 reader=threading.Thread(target=consume,daemon=True);reader.start()
 try:
  while process.poll() is None:
   if time.time()-start>=seconds or time.time()-owned_start>=args.timeout_seconds or shutil.disk_usage(r).free<2*1024**3:violations.append('owned deadline or 2GiB reserve');close();break
   try:process.wait(timeout=.5)
   except subprocess.TimeoutExpired:pass
  process.wait(timeout=10);reader.join(timeout=10)
 finally:close()
 text=chunks.decode(errors='replace');(out/(label+'-console.txt')).write_text(text)
 (out/(label+'-exit.json')).write_text(json.dumps({'exit':process.returncode,'violations':violations}))
 for line in text.splitlines():
  if line.startswith('AC11C_EXTERNAL') or 'error:' in line or 'Exception' in line or 'Assertion' in line:print(line[:1000],flush=True)
 assert not violations
 return process.returncode
assert execute(['javac','@'+str(javac_args)],'compile',90)==0
rc=execute(['java','@'+str(java_args)],'probe',120)
assert all(h(Path(p))==identity for p,identity in source_ids.items());assert all(h(Path(p))==identity for p,identity in runtime_ids.items());assert all(h(Path(p))==identity for p,identity in directory_ids.items());assert all(h(build/p)==identity for p,identity in review['compiled_classes'].items())
(out/'verification.json').write_text(json.dumps({'returncode':rc,'source_runtime_unchanged':True,'installed_core_excluded':True,'core_install':False,'proposed_registration_promoted':False,'reference_payload_sha256':hashlib.sha256(body).hexdigest(),'channels':19,'java_sources_compiled':len(sources)},indent=2))
assert rc==0,'Retained external conformance rejection; inspect all saved channel metrics before any continuation.'
print('All nineteen original AC11C external-reference gates pass on isolated proposed classes; no artifact installed or binding promoted.')
