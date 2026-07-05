package common;

/**
 * 业务自定义异常（例如菜品不存在、账号错误手动抛出）
 */
public class BusinessException extends RuntimeException{
    public BusinessException(String message) {
        super(message);
    }
}