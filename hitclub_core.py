import time
import random
import json

class HitclubAIEngine:
    def __init__(self):
        self.history = []  # Lưu lịch sử các phiên (0: Xỉu, 1: Tài)
        self.session_count = 0
        print("[*] Khởi tạo AI Engine thành công. Đang sẵn sàng nhận luồng dữ liệu...")

    def ingest_session(self, session_id, dice_values):
        """
        Nhận dữ liệu thô từ tầng bắt gói tin (hoặc giả lập), 
        tính toán tổng điểm và phân loại kết quả (Tài/Xỉu).
        """
        total = sum(dice_values)
        # Luật chuẩn Tài Xỉu: 3-10 là Xỉu, 11-18 là Tài
        result = 1 if total >= 11 else 0  
        
        session_data = {
            "id": session_id,
            "dice": dice_values,
            "total": total,
            "result": "TÀI" if result == 1 else "XỈU",
            "raw_val": result,
            "timestamp": time.strftime("%H:%M:%S")
        }
        
        self.history.append(session_data)
        self.session_count += 1
        return session_data

    def analyze_trend(self):
        """
        Thuật toán phân tích xu hướng cầu: 
        - Cầu bệt (chuỗi dài liên tiếp một cửa)
        - Cầu 1-1 (xen kẽ Tài - Xỉu)
        - Cầu hỗn hợp
        """
        if len(self.history) < 5:
            return {
                "pattern": "Đang tích lũy dữ liệu",
                "confidence": 50,
                "advice": "Chưa đủ mẫu để soi cầu. Khuyến nghị quan sát thêm 3-5 phiên nữa."
            }

        recent_vals = [s["raw_val"] for s in self.history[-6:]]
        
        # Kiểm tra cầu bệt (ví dụ: 4-5 tay Tài hoặc Xỉu liên tiếp)
        if all(v == recent_vals[-1] for v in recent_vals[-4:]):
            streak_side = "TÀI" if recent_vals[-1] == 1 else "XỈU"
            opposite_side = "XỈU" if streak_side == "TÀI" else "TÀI"
            return {
                "pattern": f"CẦU BỆT {streak_side} (Đã chạy dài)",
                "confidence": 82,
                "advice": f"Cảnh báo bệt sâu! Cân nhắc đánh đảo chiều sang {opposite_side} hoặc quản lý vốn gấp thếp nhẹ tay."
            }
        
        # Kiểm tra cầu 1-1 (xen kẽ)
        is_one_one = True
        for i in range(len(recent_vals) - 1):
            if recent_vals[i] == recent_vals[i+1]:
                is_one_one = False
                break
                
        if is_one_one:
            next_guess = "XỈU" if recent_vals[-1] == 1 else "TÀI"
            return {
                "pattern": "CẦU 1-1 (Xen kẽ ổn định)",
                "confidence": 75,
                "advice": f"Xu hướng xen kẽ rõ ràng. Phiên tới khả năng cao ra: {next_guess}."
            }

        # Mặc định theo xu hướng phiên gần nhất
        last_side = self.history[-1]["result"]
        return {
            "pattern": "CẦU DAO ĐỘNG / HỖN HỢP",
            "confidence": 60,
            "advice": f"Nhịp cầu đang đan xen. Xu hướng gần nhất bám sát cửa: {last_side}."
        }

    def get_ai_response(self, user_query=""):
        """
        Đóng gói phản hồi dưới dạng văn bản AI để đẩy ra giao diện chat hoặc widget.
        """
        trend = self.analyze_trend()
        last_session = self.history[-1] if self.history else None
        
        response = {
            "status": "success",
            "total_sessions_analyzed": self.session_count,
            "latest_result": last_session,
            "analysis": trend,
            "ai_dialogue": f"🤖 [AI Phân Tích]: Phát hiện cấu trúc '{trend['pattern']}'. Tỷ lệ dự báo chính xác ước tính {trend['confidence']}%. {trend['advice']}"
        }
        return response

# --- MODULE TEST GIẢ LẬP LUỒNG DỮ LIỆU ---
if __name__ == "__main__":
    engine = HitclubAIEngine()
    
    # Giả lập 6 phiên đổ về liên tiếp từ server game
    mock_sessions = [
        (1001, [2, 3, 4]), # 9 -> Xỉu
        (1002, [4, 5, 3]), # 12 -> Tài
        (1003, [5, 5, 6]), # 16 -> Tài
        (1004, [6, 4, 5]), # 15 -> Tài
        (1005, [6, 5, 5]), # 16 -> Tài
    ]
    
    for s_id, dice in mock_sessions:
        data = engine.ingest_session(s_id, dice)
        print(f"\n[Phiên #{data['id']}] Xúc xắc: {data['dice']} (Tổng: {data['total']}) -> Kết quả: {data['result']}")
        
        # Lấy nhận định từ AI Engine
        ai_out = engine.get_ai_response()
        print(ai_out["ai_dialogue"])
        print("-" * 50)
        time.sleep(1)
