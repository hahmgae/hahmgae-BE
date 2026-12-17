# 시드 코스

서버가 시작될 때 `courses/*.geojson` 파일의 코스를 시스템 계정(`hamgae-system`, 표시 이름 "함개") 이름으로 **공개 코스**로 등록합니다. (`global/seed/CourseSeeder`)

## 코스 추가 방법

1. https://geojson.io 에서 지도에 **선(LineString)** 으로 경로를 그립니다. 시작점부터 순서대로 찍어야 합니다.
2. 오른쪽 JSON의 `properties`에 아래 값을 넣습니다.
   - `name`: 코스 이름 (필수)
   - `walkType`: 산책 유형 코드 `SNIFF`(킁킁길) / `EASY`(사뿐길) / `COMFORT`(든든길) (필수)
   - `durationMin`: 예상 산책 시간(분) (선택, 없으면 시속 3km로 계산)
3. Save → GeoJSON으로 내려받아 이 폴더에 `*.geojson`으로 넣습니다. 한 파일에 여러 코스를 넣어도 됩니다.

## 다시 넣기 (로컬)

시스템 계정이 이미 있으면 시드를 건너뜁니다. 코스를 바꾼 뒤 다시 넣으려면:

```sql
DELETE cp FROM course_points cp JOIN courses c ON c.id = cp.course_id
  JOIN members m ON m.id = c.author_id WHERE m.login_id = 'hamgae-system';
DELETE c FROM courses c JOIN members m ON m.id = c.author_id WHERE m.login_id = 'hamgae-system';
DELETE FROM members WHERE login_id = 'hamgae-system';
```

## 현재 파일

지금 들어 있는 3개 코스(서울창포원, 중랑천, 도봉산역)는 **대략적인 초안 좌표**입니다. geojson.io에 파일을 끌어다 놓고 실제 길에 맞게 다듬어 주세요.
