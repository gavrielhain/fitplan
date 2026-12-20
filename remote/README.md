# הגדרות מרחוק (remote/config.json)

האפליקציה קוראת את הקובץ `remote/config.json` מענף `main` (לכל היותר פעם ב-6 שעות), שומרת עותק במכשיר, ומתעלמת מכל תוכן לא תקין. אם הקובץ חסר או שבור – האפליקציה ממשיכה לעבוד עם ברירות המחדל.

> חשוב: הקובץ חייב להיות JSON תקין. יש בדיקה אוטומטית (RemoteConfigTest) שנכשלת אם הוא לא נקרא נכון.

## הודעה למשתמשים

```json
"message": { "id": "2027-01-hello", "title": "שנה טובה!", "body": "נוספו 10 תרגילים חדשים לספרייה." }
```
כל `id` חדש מוצג פעם אחת (המשתמש סוגר אותו). כדי להסיר – `"message": null`.

## תרגילים חדשים

רשימה תחת `"exercises"`. כל תרגיל צריך `id` ייחודי (אותיות אנגליות קטנות, ספרות וקו תחתון), שם בעברית ובאנגלית, שרירים, ציוד, והסברים. דוגמה:

```json
{
  "id": "my_new_curl",
  "he": "כפיפת מרפקים חדשה",
  "en": "My New Curl",
  "pattern": "BICEPS_CURL",
  "primary": ["BICEPS"],
  "secondary": ["FOREARMS"],
  "req": [["DUMBBELL"]],
  "difficulty": "BEGINNER",
  "load": "DUMBBELL",
  "motion": "CURL",
  "prop": "DUMBBELL",
  "setup": "...",
  "movement": "...",
  "mistakes": "...",
  "breathing": "...",
  "safety": "...",
  "stress": ["ELBOW"],
  "unilateral": false,
  "stretch": 1,
  "score": 6
}
```
`req` היא רשימת חלופות: התרגיל זמין אם יש למשתמש **אחת** מקבוצות הציוד. `[[]]` = ללא ציוד.

## כוונון כללי התוכנית

```json
"rules": { "volumeIntermediate": 14, "restCompoundSec": 150 }
```
כל ערך נבדק ומוגבל לטווח בטוח (ראו `engine/Rules.kt`). שדות שלא צוינו נשארים בברירת המחדל.
