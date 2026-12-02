"""Stage, validate and publish only verified Maven POM/JAR files.

Publication runs deploy-file from an empty directory, never the project lifecycle.
No settings, credentials, test reports or source archives enter the bundle.
"""
import argparse
import hashlib
import json
import os
from pathlib import Path
import re
import shutil
import subprocess
import tempfile
import xml.etree.ElementTree as ET
import zipfile

ROOT = Path(__file__).resolve().parents[1]
CONFIG = ROOT / 'tools/maven-release.json'
NS = {'m': 'http://maven.apache.org/POM/4.0.0'}
REPOSITORY = 'https://ipss-078183419290.d.codeartifact.us-east-1.amazonaws.com/maven/maven-release/'
DEPLOY_GOAL = 'org.apache.maven.plugins:maven-deploy-plugin:3.1.4:deploy-file'
SAFE_COORDINATE = re.compile(r'[A-Za-z0-9][A-Za-z0-9_.-]*\Z')


def digest(path):
    hasher = hashlib.sha256()
    with path.open('rb') as source:
        for block in iter(lambda: source.read(1024 * 1024), b''):
            hasher.update(block)
    return hasher.hexdigest()


def coordinates(path):
    pom = ET.parse(path).getroot()
    def field(name):
        return pom.findtext('m:' + name, namespaces=NS) or pom.findtext('m:parent/m:' + name, namespaces=NS)
    return field('groupId'), pom.findtext('m:artifactId', namespaces=NS), field('version'), pom.findtext('m:packaging', default='jar', namespaces=NS)


def root_version():
    pom = ET.parse(ROOT / 'pom.xml').getroot()
    return pom.findtext('m:properties/m:revision', namespaces=NS) or pom.findtext('m:version', namespaces=NS)


def checked_version(version):
    if not version or not SAFE_COORDINATE.fullmatch(version) or version.endswith('-SNAPSHOT'):
        raise ValueError('A concrete release version is required')
    return version


def checked_file(bundle, relative):
    if not isinstance(relative, str) or Path(relative).name != relative or '/' in relative or '\\' in relative:
        raise ValueError('Bundle paths must be plain file names')
    path = bundle / relative
    if not path.is_file() or path.is_symlink() or path.resolve().parent != bundle.resolve():
        raise ValueError('Bundle file is missing or escapes its directory')
    return path


def check_jar(path):
    with zipfile.ZipFile(path) as jar:
        if any(name.endswith(('.java', '.dyr', '.raw', '.psout')) for name in jar.namelist()):
            raise ValueError('Source or restricted simulator files are not release artifacts')


def stage(repository, output, commit, version, config, extra_jar=None):
    checked_version(version)
    if not re.fullmatch(r'[0-9a-f]{40}', commit):
        raise ValueError('A full source commit SHA is required')
    if output.exists():
        raise ValueError('Refusing to reuse an existing bundle directory')
    output.mkdir(parents=True)
    manifest = {'schema': 1, 'sourceCommit': commit, 'version': version, 'artifacts': []}
    for item in config['artifacts']:
        group, artifact, packaging = item['groupId'], item['artifactId'], item['packaging']
        name = artifact + '-' + version
        target_pom = output / (name + '.pom')
        if item.get('generatedPom'):
            if extra_jar is None or not extra_jar.is_file():
                raise ValueError('The verified runtime JAR must be supplied')
            # Preserve the existing standalone runtime coordinate with no invented dependencies.
            project = ET.Element('project', xmlns=NS['m'])
            for key, value in [('modelVersion', '4.0.0'), ('groupId', group), ('artifactId', artifact), ('version', version), ('packaging', packaging)]:
                ET.SubElement(project, key).text = value
            ET.ElementTree(project).write(target_pom, encoding='utf-8', xml_declaration=True)
            source_jar = extra_jar
        else:
            source = repository / Path(*group.split('.')) / artifact / version
            source_pom = source / (name + '.pom')
            if coordinates(source_pom) != (group, artifact, version, packaging):
                raise ValueError('Installed Maven coordinates differ from the publication allowlist')
            shutil.copyfile(source_pom, target_pom)
            source_jar = source / (name + '.jar')
        files = [{'name': target_pom.name, 'sha256': digest(target_pom)}]
        if packaging == 'jar':
            target_jar = output / (name + '.jar')
            check_jar(source_jar)
            shutil.copyfile(source_jar, target_jar)
            files.append({'name': target_jar.name, 'sha256': digest(target_jar)})
        classifiers = item.get('classifiers', [])
        for classifier in classifiers:
            if not SAFE_COORDINATE.fullmatch(classifier) or 'source' in classifier.lower():
                raise ValueError('Invalid or source classifier')
            attachment = source / (name + '-' + classifier + '.jar')
            check_jar(attachment)
            target = output / attachment.name
            shutil.copyfile(attachment, target)
            files.append({'name': target.name, 'sha256': digest(target)})
        manifest['artifacts'].append({'groupId': group, 'artifactId': artifact, 'packaging': packaging, 'classifiers': classifiers, 'files': files})
    (output / 'manifest.json').write_text(json.dumps(manifest, indent=2) + '\n', encoding='utf-8')
    validate(output, 'v' + version, commit, config)
    return manifest


def validate(bundle, tag, commit, config):
    manifest_path = checked_file(bundle, 'manifest.json')
    if manifest_path.stat().st_size > 128 * 1024:
        raise ValueError('Oversized manifest')
    manifest = json.loads(manifest_path.read_text(encoding='utf-8'))
    version = checked_version(manifest['version'])
    if manifest.get('schema') != 1 or manifest['sourceCommit'] != commit or tag != 'v' + version:
        raise ValueError('Bundle does not match this tag and source commit')
    if not re.fullmatch(r'[0-9a-f]{40}', commit):
        raise ValueError('A full source commit SHA is required')
    expected = {(a['groupId'], a['artifactId'], a['packaging']) for a in config['artifacts']}
    found = [(a['groupId'], a['artifactId'], a['packaging']) for a in manifest['artifacts']]
    configuration = {a['artifactId']: a for a in config['artifacts']}
    if len(found) != len(expected) or set(found) != expected:
        raise ValueError('Bundle package set differs from the publication allowlist')
    names = {'manifest.json'}
    for artifact in manifest['artifacts']:
        group, name, packaging = artifact['groupId'], artifact['artifactId'], artifact['packaging']
        if not all(SAFE_COORDINATE.fullmatch(x) for x in (group, name)):
            raise ValueError('Invalid Maven coordinate')
        prefix = name + '-' + version
        classifiers = artifact.get('classifiers', [])
        if classifiers != configuration[name].get('classifiers', []):
            raise ValueError('Unexpected attachment classifiers')
        expected_names = {prefix + '.pom'} | ({prefix + '.jar'} if packaging == 'jar' else set())
        expected_names.update(prefix + '-' + c + '.jar' for c in classifiers)
        if len(artifact['files']) != len(expected_names) or {f['name'] for f in artifact['files']} != expected_names:
            raise ValueError('Unexpected files or classifiers in bundle')
        for entry in artifact['files']:
            path = checked_file(bundle, entry['name'])
            if entry['name'] in names or digest(path) != entry['sha256']:
                raise ValueError('Duplicate bundle file or checksum mismatch')
            names.add(entry['name'])
            if path.suffix == '.jar':
                check_jar(path)
            elif coordinates(path) != (group, name, version, packaging):
                raise ValueError('Bundled POM coordinates differ from the allowlist')
    if {p.name for p in bundle.iterdir()} != names:
        raise ValueError('Bundle contains files outside the manifest')
    return manifest


def deploy_commands(bundle, manifest, settings):
    commands = []
    for artifact in manifest['artifacts']:
        prefix = artifact['artifactId'] + '-' + manifest['version']
        pom = bundle / (prefix + '.pom')
        artifact_file = bundle / (prefix + ('.jar' if artifact['packaging'] == 'jar' else '.pom'))
        command = ['mvn', '-B', '-ntp', '-s', str(settings), DEPLOY_GOAL,
                         '-DrepositoryId=codeartifact', '-Durl=' + REPOSITORY,
                         '-DgroupId=' + artifact['groupId'], '-DartifactId=' + artifact['artifactId'],
                         '-Dversion=' + manifest['version'], '-Dpackaging=' + artifact['packaging'],
                         '-Dfile=' + str(artifact_file), '-DpomFile=' + str(pom), '-DgeneratePom=false']
        if artifact.get('classifiers'):
            command.extend(['-Dfiles=' + ','.join(str(bundle / (prefix + '-' + c + '.jar')) for c in artifact['classifiers']),
                            '-Dclassifiers=' + ','.join(artifact['classifiers']),
                            '-Dtypes=' + ','.join('jar' for c in artifact['classifiers'])])
        commands.append(command)
    return commands


def publish(bundle, tag, commit, config):
    manifest = validate(bundle, tag, commit, config)
    if not os.environ.get('CODEARTIFACT_AUTH_TOKEN'):
        raise ValueError('CodeArtifact authentication is required; value suppressed')
    with tempfile.TemporaryDirectory(prefix='maven-publish-', dir=os.environ.get('RUNNER_TEMP')) as folder:
        work = Path(folder)
        settings = work / 'settings.xml'
        settings.write_text('<settings><servers><server><id>codeartifact</id><username>aws</username>'
                            '<password>${env.CODEARTIFACT_AUTH_TOKEN}</password></server></servers></settings>', encoding='utf-8')
        for command in deploy_commands(bundle.resolve(), manifest, settings):
            # No project POM, .mvn extensions, lifecycle execution or shell interpolation.
            subprocess.run(command, cwd=work, check=True)
    print('Published the verified Maven artifact bundle.')


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('operation', choices=['stage', 'validate', 'publish'])
    parser.add_argument('--bundle', type=Path, required=True)
    parser.add_argument('--commit', required=True)
    parser.add_argument('--tag')
    parser.add_argument('--repository', type=Path, default=Path.home() / '.m2/repository')
    parser.add_argument('--extra-jar', type=Path)
    args = parser.parse_args()
    config = json.loads(CONFIG.read_text(encoding='utf-8'))
    try:
        if args.operation == 'stage':
            version = root_version()
            if args.tag != 'v' + version:
                raise ValueError('Release tag must match the Maven revision')
            stage(args.repository, args.bundle, args.commit, version, config, args.extra_jar)
        elif args.operation == 'validate':
            validate(args.bundle, args.tag, args.commit, config)
            print('Verified release coordinates, source commit, file allowlist and checksums.')
        else:
            publish(args.bundle, args.tag, args.commit, config)
    except (ValueError, KeyError, OSError, ET.ParseError, zipfile.BadZipFile, subprocess.CalledProcessError):
        # Do not echo authenticated command output, environment contents or parser source excerpts.
        parser.exit(1, 'Maven release bundle operation failed; credential values suppressed.\n')


if __name__ == '__main__':
    main()
