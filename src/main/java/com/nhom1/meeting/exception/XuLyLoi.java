package com.nhom1.meeting.exception;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import com.nhom1.meeting.dto.LoiResponse;

@RestControllerAdvice
public class XuLyLoi extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(XuLyLoi.class);

    @ExceptionHandler(LoiNghiepVu.class)
    public ResponseEntity<LoiResponse> loiNghiepVu(LoiNghiepVu e) {
        return ResponseEntity.status(e.getTrangThai()).body(new LoiResponse(e.getMa(), e.getMessage()));
    }

    // Lỗi quyền để Spring Security xử lý (xem SecurityConfig)
    @ExceptionHandler({ AccessDeniedException.class, AuthenticationException.class })
    public void loiQuyen(RuntimeException e) {
        throw e;
    }

    // Lỗi không lường trước: ghi log, không lộ chi tiết ra ngoài
    @ExceptionHandler(Exception.class)
    public ResponseEntity<LoiResponse> loiHeThong(Exception e) {
        log.error("Lỗi hệ thống", e);
        return ResponseEntity.internalServerError()
                .body(new LoiResponse("HT01", "Hệ thống đang gặp lỗi. Vui lòng thử lại"));
    }

    // Dữ liệu gửi lên vi phạm @NotBlank, @Email...: lấy câu báo của lỗi đầu tiên
    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException e,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        FieldError loi = e.getBindingResult().getFieldError();
        String thongBao = loi == null ? "Dữ liệu gửi lên không hợp lệ" : loi.getDefaultMessage();
        return ResponseEntity.status(status).headers(headers).body(new LoiResponse("DL01", thongBao));
    }

    // Các lỗi còn lại của Spring MVC: sai JSON, sai đường dẫn, sai phương thức...
    @Override
    protected ResponseEntity<Object> handleExceptionInternal(Exception e, Object body,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        LoiResponse loi;
        if (status.is5xxServerError()) {
            log.error("Lỗi hệ thống", e);
            loi = new LoiResponse("HT01", "Hệ thống đang gặp lỗi. Vui lòng thử lại");
        } else if (status.value() == HttpStatus.NOT_FOUND.value()) {
            loi = new LoiResponse("DL02", "Không tìm thấy dữ liệu yêu cầu");
        } else {
            loi = new LoiResponse("DL01", "Dữ liệu gửi lên không hợp lệ");
        }
        return ResponseEntity.status(status).headers(headers).body(loi);
    }
}
