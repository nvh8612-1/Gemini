import websocket
import json

# Địa chỉ WebSocket đã bắt được từ file pcap
WS_URL = "wss://cdn-hithit.kemsocket.my.id"

def on_message(ws, message):
    print(f"\n[📥 NHẬN DỮ LIỆU LIVE]: {message}")
    # Ở đây sau khi nhận JSON, ta sẽ bóc tách kết quả xúc xắc phiên Tài Xỉu
    try:
        data = json.loads(message)
        # In ra nếu có cấu trúc rõ ràng
        print(json.dumps(data, indent=2, ensure_ascii=False))
    except Exception:
        pass

def on_error(ws, error):
    print(f"[-] Lỗi kết nối: {error}")

def on_close(ws, close_status_code, close_msg):
    print("[x] Đã ngắt kết nối khỏi WebSocket server.")

def on_open(ws):
    print("[+] Đã kết nối thành công tới WebSocket của Hitclub!")
    print("[*] Đang lắng nghe dữ liệu thời gian thực... (Bấm Ctrl + C để thoát)")

if __name__ == "__main__":
    # Bật debug nếu muốn xem chi tiết luồng handshake
    # websocket.enableTrace(True)
    
    print(f"[*] Đang khởi tạo kết nối tới: {WS_URL}")
    ws = websocket.WebSocketApp(WS_URL,
                                on_open=on_open,
                                on_message=on_message,
                                on_error=on_error,
                                on_close=on_close)

    # Chạy vòng lặp duy trì kết nối
    ws.run_forever()
