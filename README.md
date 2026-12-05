# Gemini Chat (Android)

App chat AI dùng Gemini API, chạy trong WebView. Giao diện viết bằng HTML/CSS/JS nằm ở `app/src/main/assets/index.html`.

## Tính năng
- Menu 3 gạch (☰): trò chuyện mới, chọn prompt đang dùng, mở cài đặt.
- Nút ⚙ Cài đặt:
  - **API & Model:** nhập nhiều API key (mỗi dòng một key). Hết quota (429) hoặc key lỗi thì tự chuyển sang key tiếp theo và trò chuyện tiếp.
  - **Prompt:** tạo, sửa, xóa các prompt (hướng dẫn cho AI, ví dụ "Trả lời bằng tiếng Việt, ngắn gọn").
- Ô nhập và nút gửi.
- Lịch sử chat được lưu trên máy.

## Cách lấy APK từ GitHub
1. Tạo repo mới trên GitHub, đẩy toàn bộ thư mục này lên (nhánh `main`).
2. Vào tab **Actions** > chọn **Build APK** > đợi chạy xong (vài phút).
3. Mở lần chạy đó, kéo xuống mục **Artifacts** và tải `GeminiChat-debug`. Giải nén sẽ có file `app-debug.apk`.
4. Copy APK vào điện thoại, cho phép cài app từ nguồn không xác định rồi cài.

Có thể chạy thủ công bằng nút **Run workflow** (workflow_dispatch).

## Lưu ý
- API key được lưu trên máy điện thoại (localStorage), không gửi đi đâu ngoài Google Gemini.
- APK debug dùng để thử nghiệm cá nhân. Không nên phát hành công khai vì key nằm trên máy người dùng.
- Tên model mặc định là `gemini-3.5-flash-lite`. Nếu Google đổi tên model, bạn sửa ở phần Cài đặt > Model.
