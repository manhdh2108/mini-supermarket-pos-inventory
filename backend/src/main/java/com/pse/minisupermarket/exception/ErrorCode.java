package com.pse.minisupermarket.exception;

import org.springframework.http.HttpStatus;

public enum ErrorCode {

    VALIDATION_ERROR(HttpStatus.UNPROCESSABLE_ENTITY, "Dữ liệu không hợp lệ"),
    MALFORMED_REQUEST(HttpStatus.BAD_REQUEST, "Yêu cầu sai định dạng"),
    AUTH_UNAUTHORIZED(HttpStatus.UNAUTHORIZED, "Phiên đăng nhập không hợp lệ hoặc đã hết hạn"),
    AUTH_INVALID_CREDENTIALS(HttpStatus.UNAUTHORIZED, "Tên đăng nhập hoặc mật khẩu không đúng"),
    AUTH_USER_INACTIVE(HttpStatus.FORBIDDEN, "Tài khoản đã bị khóa"),
    USERNAME_DUPLICATE(HttpStatus.CONFLICT, "Tên đăng nhập đã tồn tại"),
    USER_NOT_FOUND(HttpStatus.NOT_FOUND, "Không tìm thấy tài khoản nhân viên"),
    FORBIDDEN(HttpStatus.FORBIDDEN, "Bạn không có quyền thực hiện thao tác này"),
    PRODUCT_NOT_FOUND(HttpStatus.NOT_FOUND, "Không tìm thấy sản phẩm"),
    PRODUCT_INACTIVE(HttpStatus.UNPROCESSABLE_ENTITY, "Sản phẩm đã ngừng bán"),
    SKU_DUPLICATE(HttpStatus.CONFLICT, "Mã SKU đã tồn tại"),
    BARCODE_DUPLICATE(HttpStatus.CONFLICT, "Mã vạch đã được dùng"),
    FIELD_LOCKED(HttpStatus.UNPROCESSABLE_ENTITY, "Không được đổi trường này khi đã có phát sinh"),
    RECEIPT_INVALID(HttpStatus.UNPROCESSABLE_ENTITY, "Phiếu nhập có dòng không hợp lệ"),
    UNIT_NOT_FOUND(HttpStatus.NOT_FOUND, "Không tìm thấy đơn vị bán"),
    CART_EMPTY(HttpStatus.UNPROCESSABLE_ENTITY, "Giỏ hàng trống"),
    QTY_INVALID(HttpStatus.UNPROCESSABLE_ENTITY, "Số lượng không hợp lệ"),
    DUPLICATE_LINE(HttpStatus.UNPROCESSABLE_ENTITY, "Một đơn vị bán xuất hiện hai lần trong giỏ"),
    PAYMENT_METHOD_UNSUPPORTED(HttpStatus.UNPROCESSABLE_ENTITY, "Phương thức thanh toán chưa được hỗ trợ"),
    PRICE_CHANGED(HttpStatus.UNPROCESSABLE_ENTITY, "Giá đã thay đổi, vui lòng xác nhận lại tổng tiền"),
    CASH_NOT_ENOUGH(HttpStatus.UNPROCESSABLE_ENTITY, "Tiền khách đưa chưa đủ"),
    INSUFFICIENT_STOCK(HttpStatus.CONFLICT, "Không đủ tồn bán hợp lệ"),
    STOCK_BUSY(HttpStatus.CONFLICT, "Hệ thống đang xử lý giao dịch khác, vui lòng gửi lại"),
    IDEMPOTENCY_KEY_MISSING(HttpStatus.BAD_REQUEST, "Thiếu mã yêu cầu hoàn tất"),
    IDEMPOTENCY_KEY_REUSED(HttpStatus.CONFLICT, "Mã yêu cầu đã được dùng cho một đơn hàng có nội dung khác"),
    ORDER_NOT_FOUND(HttpStatus.NOT_FOUND, "Không tìm thấy hóa đơn"),
    LAYER_NOT_FOUND(HttpStatus.NOT_FOUND, "Không tìm thấy lớp nhập"),
    ADJUST_EXCEEDS_STOCK(HttpStatus.CONFLICT, "Lượng giảm vượt tồn hiện có của lớp nhập"),
    DATE_RANGE_INVALID(HttpStatus.UNPROCESSABLE_ENTITY, "Khoảng ngày không hợp lệ"),
    INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "Lỗi hệ thống, vui lòng thử lại");

    private final HttpStatus httpStatus;
    private final String defaultMessage;

    ErrorCode(HttpStatus httpStatus, String defaultMessage) {
        this.httpStatus = httpStatus;
        this.defaultMessage = defaultMessage;
    }

    public HttpStatus getHttpStatus() {
        return httpStatus;
    }

    public String getDefaultMessage() {
        return defaultMessage;
    }
}
