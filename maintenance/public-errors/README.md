v1.2.70 / code91: 오류 파일 다운로드

PublicErrors의 로컬 오류 전송 확인창과 공개 오류 상세에 파일 다운로드 버튼을 추가했습니다. ErrorZip은 사진·촬영 시각·당시 진행 로그·입력한 닉네임을 고정 이름의 ZIP 항목으로 묶고 설정/자격 정보는 포함하지 않습니다. 로컬 오류는 사진 포함 체크를 따르며 다운로드만으로 공개 전송하거나 전송 상태를 바꾸지 않습니다. 이전 사진이 없는 기록은 사진 없음 안내를 넣습니다.

ErrorDownload는 단일 worker에서 MediaStore.Downloads의 외부 기본 볼륨에 MIME application/zip, RELATIVE_PATH=Download/냐크로로 저장합니다. IS_PENDING=1로 생성해 ZIP을 닫은 뒤0으로 공개하며 실패하면 생성한 항목을 삭제합니다. 추가 저장소 권한, 공유 Intent, FileProvider, 다른 앱 실행은 없습니다. 사용자는 저장한 ZIP을 ChatGPT 등에 직접 첨부합니다. 첫 로컬 다운로드도 기존 닉네임 입력/검증을 사용합니다.

JVM 대역으로 실제 Java ZIP 사진/로그/닉네임·자격 정보 정제·사진 제외·Unicode 파일명·Downloads 생성/쓰기/완료/실패 정리를 검사했습니다. 기존 Evidence 복구·분리 및 공개 오류 검사도 통과했습니다. APK 서명·16KB 정렬·버전·ZIP·DEX 재분해 비교로 기존 증거 수집/게임/제스처/BGM/리소스를 보존했습니다. Manifest는 버전만 변경합니다. 물리 Android 기기의 MediaStore 저장과 UI 동작은 미검증입니다. tests/run_evidence_tests.py 및 download-1.2.70.patch를 참고하세요.

v1.2.69 / code90: 오류 직전 게임 화면·진행 로그 첨부

Evidence.java keeps a bounded game-only JPEG (960px,128KiB; at most once every3 seconds) and28k-character redacted progress tail per run. An AtomicFile checkpoint is written on a separate coalescing worker; three recent runs are retained locally. The existing cropped and overlay-masked analysis bitmap is copied/compressed on the capture worker, and only promoted after the existing foreground/geometry/session/gesture-frame acceptance gates, and no extra screenshot permission or timer is added. Disk may lose the last in-flight checkpoint on abrupt process death; missing evidence is not fabricated. Captured epoch, relation=last_game_frame,30-second freshness and run start isolate old/next runs. Future/stale photos are excluded. No inference changes or gesture changes.

PublicErrors.queue freezes the correct run's snapshot into its existing local pending report. Explicit per-report public consent remains required; an additional photo checkbox and preview disclose visible game/chat/name content. Unchecked photos are omitted. Photos/logs are whitelisted and validated by server/error-evidence.sql in the PC repo. The public endpoint retains private-schema RLS and role restrictions, validates actual JPEG SOF bounds and131072-byte limit, and bounds log/report/request sizes. Legacy reports remain readable; previous missing photos/logs cannot be recovered retrospectively. Mobile archive details show the photo and PC exports it with a separate progress log and capture metadata.

Evidence.exit records Android exit reason/status/description rather than binary tombstone streams. Existing crash/ANR trigger conditions are unchanged. evidence-1.2.69.patch contains the five integration/version class edits. Compile PublicErrors/Evidence against Android35; D8 min-api30; exclude compile-only CatButtons adapters; replace only these reporting helpers in the released classes3 DEX, preserve manifest nodes/resources/music, update binary manifest version and sign with the original certificate. Never commit signing keys.

Run tests/run_evidence_tests.py --android-jar <Android35/android.jar> --json-jar <org.json20240303.jar>. JVM adapters exercise real Evidence/PublicErrors code for log freeze, bounded frame dimensions, disk restore, stale/future exclusion, run isolation, redaction and nickname validation. Android graphics/file APIs are adapted for JVM tests; physical Android capture/UI/termination is unverified. Signed APK roundtrip checks preserve all other game/vision/gesture/media classes and resources.

Public error archive Android integration, v1.2.63/code84.

PublicErrors.java uses Android APIs and the existing package-private CatButtons.ensure(Button). Compile against Android35, exclude the compile-only CatButtons stub from the shipped DEX, D8 with min-api30, and merge the resulting PublicErrors smali into the current classes3 DEX. Apply integration.patch against the disassembly of released v1.2.62. Update binary manifest to version1.2.63/code84, preserve every resource/library entry, zipalign16KB and sign with the existing key. Never commit signing keys.

PublicErrorsTest runs the actual new Java nickname/redaction code and public read-only API with JVM Handler/Looper adapters and org.json. It does not simulate Android UI. Certificate fingerprint/byte checks and roundtrip comparison retained195 existing classes unchanged and changed only3 integration/version classes, plus21 new report classes. Physical Android UI/gesture validation remains outstanding.
