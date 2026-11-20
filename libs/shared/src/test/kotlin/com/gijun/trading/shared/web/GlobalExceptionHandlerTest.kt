package com.gijun.trading.shared.web

import com.gijun.trading.kernel.exception.ConflictException
import com.gijun.trading.kernel.exception.ErrorCode
import com.gijun.trading.kernel.exception.NotFoundException
import com.gijun.trading.kernel.exception.UnprocessableException
import com.gijun.trading.kernel.exception.ValidationException
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldNotContain
import java.net.URI
import org.springframework.http.HttpMethod
import org.springframework.http.HttpStatus
import org.springframework.http.HttpStatusCode
import org.springframework.test.web.reactive.server.WebTestClient
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.reactive.resource.NoResourceFoundException
import org.springframework.web.server.MethodNotAllowedException
import org.springframework.web.server.ResponseStatusException
import org.springframework.web.server.ServerWebInputException

private enum class SampleErrorCode : ErrorCode {
    SAMPLE_INVALID,
    SAMPLE_NOT_FOUND,
    SAMPLE_DUPLICATED,
    SAMPLE_UNPROCESSABLE,
    ;

    override val code: String get() = name
}

private class SampleInvalidException : ValidationException(SampleErrorCode.SAMPLE_INVALID, "잘못된 요청")

private class SampleNotFoundException : NotFoundException(SampleErrorCode.SAMPLE_NOT_FOUND, "없다")

private class SampleDuplicatedException : ConflictException(SampleErrorCode.SAMPLE_DUPLICATED, "이미 있다")

private class SampleUnprocessableException : UnprocessableException(SampleErrorCode.SAMPLE_UNPROCESSABLE, "진행 불가능")

@RestController
private class SampleWebAdapter {
    @GetMapping("/api/samples")
    suspend fun list(): ApiResponse<List<String>> = ApiResponse.ok(listOf("a"))
}

class GlobalExceptionHandlerTest :
    FunSpec({
        val handler = GlobalExceptionHandler()

        test("HTTP status 는 예외 카테고리가 정한다") {
            GlobalExceptionHandler.statusOf(SampleInvalidException()) shouldBe HttpStatus.BAD_REQUEST
            GlobalExceptionHandler.statusOf(SampleNotFoundException()) shouldBe HttpStatus.NOT_FOUND
            GlobalExceptionHandler.statusOf(SampleDuplicatedException()) shouldBe HttpStatus.CONFLICT
            GlobalExceptionHandler.statusOf(SampleUnprocessableException()) shouldBe HttpStatus.UNPROCESSABLE_CONTENT
        }

        test("응답 본문에는 에러코드와 한국어 메시지가 담긴다") {
            val response = handler.handleDomain(SampleNotFoundException())

            response.statusCode shouldBe HttpStatus.NOT_FOUND
            response.body?.error shouldBe ApiError("SAMPLE_NOT_FOUND", "없다")
        }

        test("처리할 수 없는 요청은 422 와 에러코드로 답한다") {
            val response = handler.handleDomain(SampleUnprocessableException())

            response.statusCode.value() shouldBe 422
            response.body?.error shouldBe ApiError("SAMPLE_UNPROCESSABLE", "진행 불가능")
        }

        test("예상하지 못한 예외는 내부 정보를 숨기고 500 으로 답한다") {
            val response = handler.handleUnexpected(IllegalStateException("비밀 내부 상태"))

            response.statusCode shouldBe HttpStatus.INTERNAL_SERVER_ERROR
            response.body?.error?.code shouldBe "INTERNAL_ERROR"
        }

        test("프레임워크의 404 는 404 와 NOT_FOUND 로 답한다") {
            val response = handler.handleFramework(ResponseStatusException(HttpStatus.NOT_FOUND))

            response.statusCode shouldBe HttpStatus.NOT_FOUND
            response.body?.error shouldBe ApiError("NOT_FOUND", "요청한 경로가 없다")
        }

        test("매핑 없는 경로의 NoResourceFoundException 은 404 로 답한다") {
            val response =
                handler.handleFramework(NoResourceFoundException(URI.create("/api/stocks/005930"), "api/stocks/005930"))

            response.statusCode shouldBe HttpStatus.NOT_FOUND
            response.body?.error?.code shouldBe "NOT_FOUND"
        }

        test("메서드 불일치는 405 와 Allow 헤더로 답한다") {
            val response = handler.handleFramework(MethodNotAllowedException("POST", listOf(HttpMethod.GET)))

            response.statusCode shouldBe HttpStatus.METHOD_NOT_ALLOWED
            response.headers.allow shouldContain HttpMethod.GET
            response.body?.error shouldBe ApiError("METHOD_NOT_ALLOWED", "허용하지 않는 메서드다")
        }

        test("입력 오류는 400 으로 답하고 사유를 본문에 싣지 않는다") {
            val response = handler.handleFramework(ServerWebInputException("bad"))

            response.statusCode shouldBe HttpStatus.BAD_REQUEST
            response.body?.error?.code shouldBe "BAD_REQUEST"
            response.body?.error?.message shouldBe "요청 형식이 잘못됐다"
            response.body
                ?.error
                ?.message
                .orEmpty() shouldNotContain "bad"
        }

        test("그 밖의 4xx 는 HTTP status 이름을 코드로 쓴다") {
            val response = handler.handleFramework(ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS))

            response.statusCode shouldBe HttpStatus.TOO_MANY_REQUESTS
            response.body?.error shouldBe ApiError("TOO_MANY_REQUESTS", "요청을 처리할 수 없다")
        }

        test("프레임워크의 5xx 는 사유를 숨기고 INTERNAL_ERROR 로 답한다") {
            val response = handler.handleFramework(ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "비밀"))

            response.statusCode shouldBe HttpStatus.INTERNAL_SERVER_ERROR
            response.body?.error shouldBe ApiError("INTERNAL_ERROR", "내부 오류가 발생했다")
        }

        test("이름 없는 status 는 HTTP_숫자 를 코드로 쓴다") {
            val response = handler.handleFramework(ResponseStatusException(HttpStatusCode.valueOf(499)))

            response.statusCode.value() shouldBe 499
            response.body?.error?.code shouldBe "HTTP_499"
        }

        context("실제 디스패치") {
            val client =
                WebTestClient
                    .bindToController(SampleWebAdapter())
                    .controllerAdvice(GlobalExceptionHandler())
                    .build()

            test("없는 경로 GET 은 404 와 ApiResponse 본문으로 답한다") {
                client
                    .get()
                    .uri("/api/stocks/005930")
                    .exchange()
                    .expectStatus()
                    .isNotFound
                    .expectBody()
                    .jsonPath("$.error.code")
                    .isEqualTo("NOT_FOUND")
                    .jsonPath("$.error.message")
                    .isEqualTo("요청한 경로가 없다")
            }

            test("메서드가 다르면 405 와 Allow 헤더로 답한다") {
                client
                    .post()
                    .uri("/api/samples")
                    .exchange()
                    .expectStatus()
                    .isEqualTo(HttpStatus.METHOD_NOT_ALLOWED)
                    .expectHeader()
                    .valueEquals("Allow", "GET")
                    .expectBody()
                    .jsonPath("$.error.code")
                    .isEqualTo("METHOD_NOT_ALLOWED")
            }
        }
    })
