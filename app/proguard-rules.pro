# R8 / ProGuard 規則(只套用在 release 版)。
#
# 目前不需要任何額外的 keep 規則:
# - Compose 與 AndroidX 的 library 都自帶 consumer rules。
# - 專案沒有使用反射、序列化函式庫或 JNI。
# - SharedPreferences 的 key 是寫死的字串,列舉(Difficulty、Language)以 name() 存取;
#   name() 回傳的是建構時的原始字串,不會被混淆改掉,所以已存的資料在 release 版仍然讀得到。
#
# 之後如果加了會用到反射的函式庫(例如 JSON 序列化),請在這裡補上對應的 -keep 規則。
