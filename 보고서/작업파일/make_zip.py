# 제출용 프로젝트 압축 파일 만들기
# 실행: python 보고서/작업파일/make_zip.py  (프로젝트 폴더 어디서 실행해도 됨)
# 넣는 것: app/src (java, res, AndroidManifest.xml, 단위 테스트), gradle 빌드 파일, gradle wrapper
# 빼는 것: build/, .gradle/, .idea/, local.properties(내 PC 경로), 강의자료/, 보고서/, pptx, HANDOFF.md
import os
import zipfile

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
OUT = os.path.join(ROOT, '보고서', 'CampusWizard_프로젝트.zip')

INCLUDE_FILES = [
    'build.gradle.kts', 'settings.gradle.kts', 'gradle.properties', 'gradlew', 'gradlew.bat',
    'app/build.gradle.kts', 'app/proguard-rules.pro', 'app/.gitignore', '.gitignore',
]
INCLUDE_DIRS = ['app/src', 'gradle']
SKIP_PARTS = {'build', '.gradle', '.idea'}

files = []
for f in INCLUDE_FILES:
    if os.path.isfile(os.path.join(ROOT, f)):
        files.append(f)
for d in INCLUDE_DIRS:
    for base, dirs, names in os.walk(os.path.join(ROOT, d)):
        dirs[:] = [x for x in dirs if x not in SKIP_PARTS]
        for n in names:
            files.append(os.path.relpath(os.path.join(base, n), ROOT).replace('\\', '/'))

with zipfile.ZipFile(OUT, 'w', zipfile.ZIP_DEFLATED) as z:
    for f in sorted(files):
        z.write(os.path.join(ROOT, f), 'CampusWizard/' + f)

print(len(files), 'files ->', OUT)
