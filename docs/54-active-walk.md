# 미종료 산책 복구 · Issue #54

`GET /api/v1/walks/active`는 JWT 회원의 미종료 산책 한 건을 조회한다. Path·Query 파라미터와 요청 본문은 없다. 조회만으로 재개하거나 상태를 바꾸지 않는다.

```http
GET /api/v1/walks/active HTTP/1.1
Authorization: Bearer <accessToken>
```

## 200 OK · 산책이 있는 경우

`data`는 기존 산책 상세와 같은 구조에 `dogId`(Long), `nextSeq`(integer)를 추가한 객체다. 별도 detail 래퍼는 없다. 기존 상세 API의 응답은 변경되지 않는다.

```json
{
  "success": true,
  "code": "OK",
  "message": "성공",
  "data": {
    "dogId": 7,
    "nextSeq": 3,
    "walkId": 101,
    "status": "RUNNING",
    "segmentNo": 1,
    "activeDurationMs": 20000,
    "currentSpeedMps": 1.112,
    "mode": "COURSE_GUIDED",
    "dogName": "콩이",
    "name": null,
    "courseId": null,
    "startedAt": "2026-12-18T05:00:00Z",
    "endedAt": null,
    "distanceM": 11.12,
    "avgSpeedMps": null,
    "followedCourseId": 34,
    "points": [
      {"seq": 0, "segmentNo": 1, "recordedAt": "2026-12-18T05:00:00Z", "latitude": 37.65, "longitude": 127.016, "accuracyM": 3},
      {"seq": 1, "segmentNo": 1, "recordedAt": "2026-12-18T05:00:10Z", "latitude": 37.6501, "longitude": 127.016, "accuracyM": 3}
    ],
    "progress": {
      "followedCourseId": 34,
      "remainingDistanceM": 44.48,
      "matchStatus": "ON_ROUTE",
      "progressPercent": 20
    }
  }
}
```

## 200 OK · 미종료 산책 없음

기록이 없거나 모두 종료되었으면 다음을 반환한다. 다른 회원의 기록은 포함하지 않는다.

```json
{"success":true,"code":"OK","message":"성공","data":null}
```

JWT 누락·만료·무효 시 401 UNAUTHORIZED. 따라가는 원본 코스의 좌표가 없으면 기존 상세 조회와 동일하게 422 COURSE_START_POINT_NOT_FOUND.

## 화면 복구

페이지 진입·새로고침 또는 중복 시작 409 이후 조회한다. 세션이 있으면 새 산책을 생성하지 않는다. 아래 경로는 `/api/v1/walks/{walkId}` 기준이다.

| 상태 | 처리 |
| --- | --- |
| RUNNING | 경로와 지표를 복구하고 다음 신규 좌표를 POST /points로 전송한다. |
| PAUSED | 정지 화면을 유지한다. 사용자 재개 시 POST /resume 응답의 새 segmentNo를 쓴다. |
| END_CONFIRM | 종료 확인 창을 복원한다. POST /complete로 확정하거나 POST /end-cancel 응답의 상태와 구간 번호를 적용한다. |

- nextSeq는 필터링 전 마지막 저장 seq + 1이다. 저장된 좌표가 없으면 0이다. 예시는 seq 2가 정확도 기준으로 경로에서 제외된 경우다. points 길이나 마지막 표시 좌표로 다음 순번을 추정하지 않는다.
- 구간 전환 시에도 seq를 초기화하지 않는다. 새 좌표는 현재 구간의 측정 시각을 사용하고 이전 저장 시각보다 늦어야 한다. 여러 탭에서 동시 업로드하지 않는다.
- activeDurationMs는 활성 시간(ms), distanceM은 이동 거리(m), currentSpeedMps는 속도(m/s)다. points는 유효 경로이며 구간이 다르면 선을 끊는다.
- progress는 COURSE_GUIDED에만 있고 남은 거리(m), 매칭 상태, 진행률(%)을 담는다. DOG_MAP은 followedCourseId가 있어도 progress는 null이다. 원본 코스 경로가 필요하면 GET /api/v1/courses/{followedCourseId}/route를 사용한다.
