package com.dao.common.exception;


/**
 * 异常类
 * 
 * @author wangrifeng
 */
public class SsoException extends RuntimeException
{

    /**
     * 序列号
     */
    private static final long serialVersionUID = 4584802195870886043L;

    private String code;

    private String message;


    public String getCode()
    {
        return code;
    }

    public String getMessage()
    {
        return message;
    }

    public SsoException(String code, String msgFormat, Object... args)
    {
        super(String.format(msgFormat, args));

        this.code = code;
        this.message = String.format(msgFormat, args);
    }

    public SsoException()
    {
        super();
    }

    public SsoException(String code, String desc)
    {
        this.code = code;
        this.message = desc;
    }

    public SsoException(String message, Throwable cause)
    {
        super(message, cause);
    }

    public SsoException(Throwable cause)
    {
        super(cause);
    }

    public SsoException(String message)
    {
        super(message);
    }

    public SsoException(String code, String desc, Throwable cause)
    {
        super(cause);
        this.code = code;
        this.message = desc;
    }

}
