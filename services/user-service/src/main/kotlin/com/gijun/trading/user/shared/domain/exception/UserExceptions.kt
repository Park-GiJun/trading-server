package com.gijun.trading.user.shared.domain.exception

import com.gijun.trading.kernel.exception.ConflictException
import com.gijun.trading.kernel.exception.UnauthorizedException
import com.gijun.trading.kernel.exception.ValidationException

class InvalidSignupException(
    reason: String,
    cause: Throwable? = null,
) : ValidationException(
        errorCode = UserErrorCode.INVALID_SIGNUP,
        message = "가입 요청이 올바르지 않습니다: $reason",
        cause = cause,
    )

class EmailTakenException :
    ConflictException(
        errorCode = UserErrorCode.EMAIL_TAKEN,
        message = "이미 가입한 이메일입니다",
    )

class InvalidCredentialsException :
    UnauthorizedException(
        errorCode = UserErrorCode.INVALID_CREDENTIALS,
        message = "이메일 또는 비밀번호가 올바르지 않습니다",
    )
