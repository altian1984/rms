package com.dao.common.exception;


import com.dao.common.*;
import com.dao.common.log.RMSLogService;
import com.dao.interceptor.UserThreadLocalManager;
import com.dao.translate.I18nService;
import com.dao.translate.MessageConstant;
import com.dao.util.Util;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.NoHandlerFoundException;

/**
 * 统一异常处理类
 *
 * @author wangrifeng
 * @date 2019-02-26 15:21
 */
@ControllerAdvice
@Slf4j
public class ExceptionHandlerCommon {
    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    private I18nService i18nService;

    @ExceptionHandler(RMSException.class)
    @ResponseBody
    public ResponseDTO WCSExceptionHandler(RMSException wcsException){
        String message = "FAILED";
        if (wcsException.getMessage() != null){
            message = wcsException.getMessage();
        }
        return exceptionResponse(message,wcsException);
    }

    @ExceptionHandler(SsoException.class)
    @ResponseBody
    public ResponseEntity SSOExceptionHandler(SsoException ssoException){
        String message = "FAILED";
        if (ssoException.getMessage() != null){
            message = ssoException.getMessage();
        }
        return new ResponseEntity(exceptionResponse(message,ssoException), HttpStatus.UNAUTHORIZED);
    }

    // 处理请求方法不支持异常（如不是POST请求）
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    @ResponseBody
    public ResponseDTO handleHttpRequestMethodNotSupportedException(
            HttpRequestMethodNotSupportedException e) {
        return exceptionResponse(MessageConstant.PLATFORM_EXCEPTION_API_NOT_SUPPORT,e);
    }

    @ExceptionHandler({MissingServletRequestParameterException.class,
            MethodArgumentNotValidException.class,
            HttpMessageNotReadableException.class})
    @ResponseBody
    public ResponseDTO handleParameterException(Exception e) {
        String exceptionType;
        if (e instanceof MissingServletRequestParameterException) {
            exceptionType = MessageConstant.PLATFORM_EXCEPTION_API_PARAMETER_MISS;
        } else if (e instanceof MethodArgumentNotValidException) {
            exceptionType = MessageConstant.PLATFORM_EXCEPTION_API_PARAMETER_INVALID;
        } else {
            exceptionType = MessageConstant.PLATFORM_EXCEPTION_API_MESSAGE_NOT_READABLE;
        }

        return exceptionResponse(exceptionType,e);
    }

    // 处理接口不存在异常
    @ExceptionHandler(NoHandlerFoundException.class)
    @ResponseBody
    public ResponseDTO handleNoHandlerFoundException(NoHandlerFoundException e) {
        return exceptionResponse(MessageConstant.PLATFORM_EXCEPTION_API_NOT_FOUND,e);
    }

    /**
     * 捕捉全局异常，统一处理
     * @param exception
     * @return
     */
    @ResponseBody
    @ExceptionHandler(Exception.class)
    public ResponseDTO globalExceptionHandle(Exception exception){
        return exceptionResponse(MessageConstant.PLATFORM_EXCEPTION_API_ERROR,exception);
    }

    protected ResponseDTO exceptionResponse(String message,Exception exception){
        ResponseDTO responseDTO = new ResponseDTO<>();
        responseDTO.setCode(ResultCode.FAILED.getCode());
        responseDTO.setTraceId(TrackIdManager.getTrackId());
        String languageType = UserThreadLocalManager.getUserLanguage();
        String messageValue = i18nService.getValueFromI18nByLanguage(message, languageType);
        responseDTO.setMessage(messageValue);
        rmsLogService.apiError(SiteIdThreadLocalManager.getSiteId(), exception, "接口调用异常,错误信息[{}]", Util.getExceptionInfo(exception));
        return responseDTO;
    }
}
