package com.hospital.stoma.common;

public final class ErrorCode {
    private ErrorCode() {
    }

    public static final int OK = 200;
    public static final int BAD_REQUEST = 400;
    public static final int UNAUTHORIZED = 401;
    public static final int PATIENT_TOKEN_INVALID = 40101;
    public static final int FORBIDDEN = 403;
    public static final int NOT_FOUND = 404;
    public static final int CONFLICT = 409;
    public static final int BIND_CODE_INVALID = 42201;
    public static final int BIND_CODE_LOCKED = 42202;
    public static final int SCALE_CONFIG_PENDING = 42203;
    public static final int TEMPLATE_CONFIG_PENDING = 42204;
    public static final int SCALE_INCOMPLETE = 42205;
    public static final int PLAN_ADJUST_NEED_APPROVAL = 42206;
    public static final int ACT_QUOTA_FULL = 42207;
    public static final int PWD_MUST_CHANGE = 42208;
    public static final int LOGIN_LOCKED = 42209;
    public static final int INTERNAL_ERROR = 500;
    public static final int AI_TIMEOUT = 50401;
}