# 1.2.77 시작 직후 종료 수정

오류 첨부의 실제 Java 스택은 Engine.step의 NoSuchFieldError: season3Scroll입니다.
첨부 자체 버전/API는 1.2.74/API37이며, 별도 사용자 설명은 S7/1.2.75입니다.
이 둘이 같은 실행/기기라고 단정하지 않습니다. 공개 유지보수 기록에 사용자 로그,
닉네임, 보고서 ID, 앱 설치 경로를 포함하지 않습니다.

1.2.75 및 최신1.2.76 APK를 분해해 Engine/Vision은 Engine$Facts.season3Scroll:Z를
읽고/쓰는데 필드 선언에는 season2Scroll만 있는 것을 확인했습니다. 모델명과 무관한
APK 내부 연결 결함입니다. Engine$Facts에 동일한 package-private boolean 필드만
추가합니다. Java 기본값false이며 실제 Vision이 해당 상황에서true로 설정합니다.
Engine/Vision 동작을 바꾸거나 예외를 숨겨 계속 실행하지 않습니다.

검증:

- 기존1.2.75/76의 전체 앱 필드 참조 검사에서 같은 누락2개(읽기/쓰기)를 검출.
- 수정 최종DEX276클래스 / 앱 필드 접근4716개에서 누락·static/instance 불일치0개.
- 실제 APK의 Engine/SkillSlotTimer를 dex2jar2.4로 변환해 JVM에서 기존
  NoSuchFieldError를 재현. Reframe은 변환본의 JVM stack map만 생성하며 APK에
  포함하지 않습니다. Android ART 실기기 검증을 대체하지 않습니다.
- 수정본의 기본 시작, 시즌2/3/일반 목록, 솔로/파티, 파티 보상 후 재입장,
  중복행동 간격, reset, 협동미션 우선처리17개 검사 통과.
- 기존 서명과16KB ZIP 정렬, manifest버전1.2.77/code98, ZIP CRC,
  다른DEX·리소스·음원·권한 보존 및 최종DEX재분해 변경범위를 검사.
- 실제 갤럭시 탭S7 실행/게임OCR·터치 검증은 수행하지 못했습니다.

재현/검사:

```sh
python3 field-linkage.py /path/to/apktool-output
# 원본은 season3Scroll의 읽기/쓰기에서 실패해야 하고 수정본은0개여야 합니다.
# 실제 Engine JVM검사에는 dex-tools-v2.4의 d2j-dex2jar.sh 및 ASM9.5가 필요합니다.
# EngineScrollTest.java를 수정JAR로 컴파일한 뒤,
# Reframe.java로 Engine/SkillSlotTimer 클래스의 stack map을 생성합니다.
# 수정JAR: java -cp tests:fixed-engine.jar kr.abyss.helper.EngineScrollTest
# 원본JAR: java -cp tests:original-engine.jar kr.abyss.helper.EngineScrollTest reproduce
# 원본 실행은 java.lang.NoSuchFieldError(season3Scroll)로 실패해야 합니다.
```

빌드:1.2.76의 classes3.dex를 단독DEX APK로 apktool2.12.1로 분해하고
integration-1.2.77.patch를 적용합니다. MainActivity의1.2.76표시를1.2.77로,
ReleaseInfo의version/code를1.2.77/98로 변경한 뒤 apktool b -na -api30으로
조립합니다. package.py로 원본APK의classes3.dex와manifest버전만 교체합니다.
zipalign -P16 및 기존키로 서명하고 최종APK를 다시 검증합니다.
서명키·비밀번호·임시변환JAR·사용자오류ZIP은 저장소에 올리지 않습니다.
