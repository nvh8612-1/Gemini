CÀI ĐÈ (KHÔNG CẦN GỠ APP) - chỉ cần làm 1 lần
1. Trong Termux, lấy mã base64 của khóa ký (file .jks):
     base64 -w0 /sdcard/Download/lunaa-release.jks
   (đổi đường dẫn nếu file nằm chỗ khác)
2. Trên GitHub: repo > Settings > Secrets and variables > Actions > New repository secret, tạo 4 secret:
     KEYSTORE_BASE64  = chuỗi base64 ở bước 1
     KEYSTORE_PASSWORD = mật khẩu keystore
     KEY_ALIAS         = alias của khóa
     KEY_PASSWORD      = mật khẩu của khóa
3. Không đưa file .jks hay keystore.b64 lên repo (repo public sẽ lộ khóa).
4. Lần đầu: gỡ app cũ một lần rồi cài APK mới (vì APK cũ ký bằng khóa khác).
5. Từ đó trở đi: build xong, tải APK mới và cài đè lên, dữ liệu chat được giữ.
