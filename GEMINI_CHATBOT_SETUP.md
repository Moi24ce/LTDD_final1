# HƯỚNG DẪN CẤU HÌNH & SỬ DỤNG CHATBOT COFFEE AI (GOOGLE GEMINI)

Tài liệu này mô tả chi tiết cách tích hợp, cấu hình Firebase AI Logic (miễn phí), đăng ký Firebase App Check Debug Token và kiểm thử chatbot **COFFEE AI** trong dự án **COFFEE WORLD** (`com.example.cuoiki2`).

---

## 1. Mô tả chatbot

- **Tên hiển thị**: **COFFEE AI – Trợ lý tư vấn đồ uống thông minh**
- **Vị trí truy cập**: Thẻ **COFFEE AI** nổi bật ngay trên màn hình Trang chủ (`HomeFragment`), không ảnh hưởng 4 tab điều hướng hiện có.
- **Khả năng chính**:
  - Trò chuyện tự nhiên bằng tiếng Việt với phản hồi dạng **streaming** theo thời gian thực.
  - Đọc trực tiếp thực đơn sản phẩm thật từ Firestore (`products`: tên món, danh mục, giá size M, giá size L, tình trạng tồn kho).
  - Gợi ý đồ uống theo khẩu vị, đồ uống không chứa cà phê, và lọc theo ngân sách.
  - So sánh giá và tư vấn chọn size M / L.
  - Ghi nhớ mạch hội thoại nhiều lượt (`startChat()`) trong suốt phiên mở và khi xoay màn hình; tự động tạo cuộc trò chuyện mới mỗi khi đóng/mở lại cửa sổ chatbot hoặc đổi tài khoản đăng nhập, đồng thời có nút xóa/tạo cuộc trò chuyện mới thủ công.
  - Không bịa tên món, không bịa giá, không giới thiệu sản phẩm đã hết hàng như đang còn hàng.

---

## 2. Kiến trúc tích hợp (MVVM + Repository Pattern)

Toàn bộ mã nguồn chatbot được module hóa trong package `com.example.cuoiki2.chatbot`, không gọi Gemini trực tiếp từ Activity/Fragment và không làm thay đổi các màn hình hay nghiệp vụ cũ:

```text
app/src/
├── debug/java/com/example/cuoiki2/firebase/
│   └── AppCheckInitializer.kt          # Chỉ cài DebugAppCheckProviderFactory cho bản Debug
├── release/java/com/example/cuoiki2/firebase/
│   └── AppCheckInitializer.kt          # Stub cho Release (chưa bật Debug Provider)
└── main/
    ├── java/com/example/cuoiki2/
    │   ├── ShopApplication.kt          # Khởi tạo FirebaseApp + AppCheckInitializer.init(this)
    │   ├── HomeFragment.kt             # Mở ChatbotActivity khi nhấn thẻ COFFEE AI
    │   ├── repository/ProductRepository.kt  # Cung cấp getLatestProductsForAi() từ Firestore
    │   └── chatbot/
    │       ├── ChatbotActivity.kt      # Giao diện chat (ViewBinding + WindowInsets + IME)
    │       ├── config/GeminiConfig.kt  # Tập trung tên model và giới hạn quota
    │       ├── model/ChatMessage.kt    # Model tin nhắn USER / AI
    │       ├── adapter/ChatMessageAdapter.kt  # RecyclerView ListAdapter
    │       ├── repository/GeminiChatRepository.kt # Firebase AI Logic + streaming + error mapping
    │       ├── viewmodel/ChatbotViewModel.kt  # Trạng thái hội thoại, rate limit, lưu local
    │       └── util/
    │           ├── ChatPromptBuilder.kt       # System Instruction + ngữ cảnh thực đơn Firestore
    │           └── ChatHistoryStorage.kt      # Lưu/xóa lịch sử cục bộ bằng SharedPreferences
    └── res/layout/
        ├── activity_chatbot.xml
        ├── item_chat_user.xml
        └── item_chat_ai.xml
```

---

## 3. Các thư viện mới đã thêm

Quản lý thống nhất qua Firebase Android BoM trong `gradle/libs.versions.toml` và `app/build.gradle.kts` (không dùng dependency trùng lặp):

- `com.google.firebase:firebase-bom:34.2.0` *(tương thích với Kotlin `2.0.21` hiện có của dự án và cung cấp `firebase-ai:17.2.0`)*
- `implementation("com.google.firebase:firebase-ai")` — Firebase AI Logic SDK chính thức.
- `debugImplementation("com.google.firebase:firebase-appcheck-debug")` — App Check Debug Provider (chỉ biên dịch và đóng gói trong bản `debug`, hoàn toàn không tồn tại trong bản `release`).

---

## 4. Cấu hình Firebase AI Logic (Miễn phí – Không cần Billing)

- **Firebase Project đang kết nối**: `cuoiky2-8f13c` (`app/google-services.json`, `package_name = com.example.cuoiki2`, tên app trên Console: `coffee_cuoiky`).
- **Nhà cung cấp AI**: `GenerativeBackend.googleAI()` (**Gemini Developer API** – hoạt động trên gói **Spark** miễn phí, **không** dùng Vertex AI trả phí, **không** cần liên kết Cloud Billing hay thẻ ngân hàng).
- **Model cấu hình**: `gemini-3.5-flash-lite` (tập trung tại `GeminiConfig.MODEL_NAME`, 100% Free Tier trên gói Spark, phản hồi nhanh và ổn định hơn khi `gemini-3.8-flash` bị quá tải 503).
- **Các bước kiểm tra trên Firebase Console**:
  1. Mở Firebase Console → chọn đúng project **`cuoiky2-8f13c`**.
  2. Vào mục **AI Logic** (Build → AI Logic).
  3. Đảm bảo đã bật **Gemini Developer API** (không cần bật Vertex AI Gemini API).
  4. Xác nhận ứng dụng Android **`coffee_cuoiky`** (`com.example.cuoiki2`) có trong danh sách ứng dụng.

---

## 5. Cách cấu hình App Check Debug

- Trong bản **Debug**, `ShopApplication.onCreate()` gọi `AppCheckInitializer.init(this)` (nằm ở `app/src/debug/java/...`) để đăng ký `DebugAppCheckProviderFactory.getInstance()` trước mọi yêu cầu Firebase AI Logic.
- Không có bất kỳ Debug Token nào bị hardcode trong source code.
- Trong bản **Release**, `app/src/release/java/.../AppCheckInitializer.kt` là stub an toàn và không chứa `firebase-appcheck-debug`.

---

## 6. Cách lấy Debug Token

1. Kết nối điện thoại Xiaomi (hoặc máy ảo) với máy tính qua cáp USB (đã bật USB Debugging).
2. Chạy bản **Debug** từ Android Studio (**Run 'app'**) hoặc cài file `app/build/outputs/apk/debug/app-debug.apk`.
3. Mở cửa sổ **Logcat** trong Android Studio.
4. Lọc theo từ khóa:
   ```text
   DebugAppCheckProvider
   ```
5. Tìm dòng log có dạng:
   ```text
   D  Enter this debug secret into the allow list in the Firebase Console for your project: xxxxxxxx-xxxx-xxxx-xxxx-xxxxxxxxxxxx
   ```
6. Sao chép chuỗi UUID (`xxxxxxxx-xxxx-xxxx-xxxx-xxxxxxxxxxxx`) — đây chính là **Debug Token** của thiết bị.

*(Nếu chưa thấy dòng log khi vừa mở app, hãy nhấn vào thẻ **COFFEE AI** trên trang chủ và gửi thử 1 câu hỏi để kích hoạt yêu cầu App Check token.)*

---

## 7. Cách đăng ký Debug Token trên Firebase Console

1. Mở **Firebase Console** → chọn project **`cuoiky2-8f13c`**.
2. Ở thanh bên trái, chọn **Build → App Check**.
3. Chuyển sang tab **Apps**.
4. Tìm ứng dụng **`coffee_cuoiky`** (`com.example.cuoiki2`), nhấn biểu tượng dấu 3 chấm (`⋮`) bên phải → chọn **Manage debug tokens**.
5. Nhấn **Add debug token**:
   - **Name**: nhập tên gợi nhớ (ví dụ: `Xiaomi Dev`).
   - **Token**: dán chuỗi UUID vừa sao chép từ Logcat.
6. Nhấn **Save**.
7. Chờ khoảng 1–2 phút, sau đó mở lại ứng dụng và gửi câu hỏi trong **COFFEE AI**.

---

## 8. Cách chạy trên điện thoại

- **Cách 1 (Android Studio)**: Chọn thiết bị Xiaomi trên thanh công cụ → nhấn **Run** (`Shift + F10`).
- **Cách 2 (Terminal / Gradle + ADB)**:
  ```powershell
  .\gradlew.bat assembleDebug --no-daemon
  adb install -r -t app\build\outputs\apk\debug\app-debug.apk
  ```

---

## 9. Cách kiểm tra chatbot

Thực hiện lần lượt các kịch bản sau trên điện thoại (sau khi đã đăng ký Debug Token ở mục 7):

1. **Mở Trang chủ (`HomeFragment`)**: kiểm tra thẻ **COFFEE AI** hiển thị đẹp, không che banner hay danh sách sản phẩm.
2. **Mở COFFEE AI**: kiểm tra lời chào mặc định và 4 nút gợi ý nhanh.
3. **Hỏi theo ngân sách**: gửi *"Tôi có 30.000đ, gợi ý đồ uống nào?"* → kiểm tra món và giá khớp đúng dữ liệu trên Firestore.
4. **Hỏi giá size L**: gửi *"Bạc xỉu size L bao nhiêu?"* → kiểm tra khớp đúng trường `priceL`.
5. **Hỏi đồ uống không cà phê**: gửi *"Có đồ uống nào không có cà phê?"* → chỉ gợi ý trà/trà sữa/nước ép/sinh tố/sữa chua/soda còn hàng.
6. **Hội thoại nhiều lượt**: hỏi *"Tôi muốn uống trà"* → chọn loại → hỏi tiếp *"Món đầu tiên bao nhiêu?"* để kiểm tra khả năng nhớ ngữ cảnh.
7. **Xoay màn hình & thoát ra vào lại**: xác nhận lịch sử tin nhắn được giữ nguyên.
8. **Xóa hội thoại**: nhấn biểu tượng thùng rác trên header → xác nhận tạo mới cuộc trò chuyện và hiện lại 4 gợi ý nhanh.
9. **Kiểm tra mất Internet**: tắt Wi-Fi/4G và gửi câu hỏi → ứng dụng báo lỗi tiếng Việt thân thiện, không crash.
10. **Kiểm tra chống spam & tin nhắn quá dài**: gửi liên tiếp quá nhanh (< 2.5 giây) → xuất hiện thông báo nhắc chờ.
11. **Kiểm tra chức năng cũ**: giỏ hàng, chi tiết sản phẩm, yêu thích, đăng nhập/đăng ký, đặt hàng và Admin đều hoạt động bình thường.

---

## 10. Giới hạn miễn phí và kiểm soát quota

Gemini Developer API Free Tier có giới hạn số request mỗi phút (RPM) và mỗi ngày (RPD) theo chính sách hiện hành của Google (không miễn phí vô hạn). Ứng dụng đã áp dụng các cơ chế bảo vệ quota:

- Giới hạn độ dài mỗi tin nhắn người dùng: tối đa **500 ký tự**.
- Giới hạn token phản hồi đầu ra: `maxOutputTokens = 1024`.
- Giới hạn lịch sử hội thoại gửi kèm lên Gemini: tối đa **10 tin nhắn gần nhất** (5 lượt hỏi–đáp).
- Giới hạn số sản phẩm đưa vào ngữ cảnh: tối đa **60 sản phẩm** (ưu tiên món còn hàng), chỉ gửi thông tin tóm tắt 1 dòng/món.
- Giới hạn tốc độ gửi cục bộ: tối thiểu **2.5 giây** giữa các lần gửi, chặn gửi lặp cùng câu hỏi trong 8 giây và chặn bấm gửi khi AI đang trả lời.
- Không sử dụng Google Search Grounding, Maps Grounding, Image Generation, TTS trả phí, Cloud Functions hay Vertex AI.
- Không tự động retry vô hạn và không tự động chuyển sang model trả phí.

---

## 11. Những lỗi phổ biến và cách xử lý

| Hiện tượng / Thông báo | Nguyên nhân thường gặp | Cách xử lý |
|---|---|---|
| *"Chưa xác thực được Firebase App Check..."* | Chưa đăng ký Debug Token cho thiết bị đang chạy | Làm theo Mục 6 & Mục 7 để đăng ký Debug Token trên Firebase Console. |
| *"Firebase AI Logic (Gemini Developer API) chưa được bật..."* | Chưa kích hoạt AI Logic trên Firebase Console | Vào Firebase Console → AI Logic → kích hoạt **Gemini Developer API** (Spark). |
| *"Máy chủ Google Gemini hiện đang quá tải tạm thời (503)..."* | Server Free Tier của Google đang bận đột xuất | Đợi vài giây rồi gửi lại câu hỏi. |
| *"Mô hình miễn phí `gemini-3.5-flash-lite` hiện chưa khả dụng..."* | Model bị giới hạn theo tài khoản/khu vực hoặc Google đổi tên model | Kiểm tra danh sách model Free Tier trên Firebase AI Logic và cập nhật duy nhất hằng `MODEL_NAME` trong `GeminiConfig.kt`. |
| *"COFFEE AI tạm thời đạt giới hạn miễn phí (quota)..."* | Vượt giới hạn RPM/RPD của Free Tier | Chờ 1 phút (hoặc sang ngày mới nếu hết RPD); không tự nâng cấp gói trả phí nếu không muốn phát sinh phí. |
| *"Không có kết nối Internet..."* | Điện thoại mất Wi-Fi / 4G | Bật lại kết nối mạng và gửi lại câu hỏi. |
| *"Không thể truy cập dữ liệu thực đơn từ Firestore..."* | Mạng yếu hoặc Firestore Rules chặn đọc `products` | Kiểm tra mạng và quyền đọc collection `products` trên Firestore. |

---

## 12. Lưu ý bảo mật & phát hành Release

- **Không nhúng Gemini API key** vào mã nguồn Android (Firebase AI Logic quản lý kết nối an toàn qua Firebase).
- **Không hardcode và không commit Debug Token** lên GitHub hay bất kỳ file cấu hình nào.
- **Không gửi dữ liệu nhạy cảm lên AI**: `ChatPromptBuilder` chỉ đọc trường công khai của `products` (`name`, `category`, `price`, `priceL`, `stock`), tuyệt đối không gửi mật khẩu, email, OTP, địa chỉ, thông tin thanh toán hay đơn hàng của khách hàng.
- **Khi phát hành bản Release lên Google Play (sau này)**:
  - Tuyệt đối không dùng `firebase-appcheck-debug`.
  - Thêm `releaseImplementation("com.google.firebase:firebase-appcheck-playintegrity")` và cài đặt `PlayIntegrityAppCheckProviderFactory.getInstance()` trong `app/src/release/java/com/example/cuoiki2/firebase/AppCheckInitializer.kt`, sau đó đăng ký chứng chỉ SHA-256 Play Integrity trên Firebase Console → App Check.
