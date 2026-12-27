package bg.guitarschool.service;

/** Нарушено бизнес правило на школата. */
public class BusinessRuleException extends RuntimeException {

    public BusinessRuleException(String message) {
        super(message);
    }
}
