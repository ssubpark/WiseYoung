package com.example.app.network

import com.example.app.data.model.*
import retrofit2.Response
import retrofit2.http.*

interface ApiService {
    
    // ========== 인증 ==========
    
    /**
     * 로그인
     * POST /auth/login
     * 백엔드에서 String을 반환 (LOGIN_SUCCESS, USER_NOT_FOUND 등)
     */
    @POST("auth/login")
    suspend fun login(@Body request: LoginRequest): Response<String>

    /**
     * 회원가입
     * POST /auth/register
     * 백엔드에서 String을 반환
     */
    @POST("auth/register")
    suspend fun register(@Body request: RegisterRequest): Response<String>
    
    /**
     * 프로필 조회
     * GET /auth/profile
     */
    @GET("auth/profile")
    suspend fun getProfile(
        @Header("Authorization") authorization: String? = null
    ): Response<ApiResponse<ProfileResponse>>
    
    /**
     * 프로필 저장/업데이트
     * POST /auth/profile
     */
    @POST("auth/profile")
    suspend fun saveProfile(@Body request: ProfileRequest): Response<ApiResponse<String>>
    
    /**
     * FCM Push Token 저장/업데이트
     * POST /auth/push-token
     */
    @POST("auth/push-token")
    suspend fun savePushToken(@Body request: PushTokenRequest): Response<ApiResponse<String>>
    
    /**
     * 로그아웃
     * POST /auth/logout
     */
    @POST("auth/logout")
    suspend fun logout(
        @Header("X-User-Id") userId: String
    ): Response<ApiResponse<String>>
    
    /**
     * 회원탈퇴
     * DELETE /auth/account
     * 이메일과 OTP를 받아서 검증 후 탈퇴 처리
     * 
     * 참고: Retrofit의 @DELETE는 기본적으로 body를 지원하지 않으므로
     * @HTTP 어노테이션을 사용하여 DELETE 메서드에 body를 포함시킵니다.
     */
    @HTTP(method = "DELETE", path = "auth/account", hasBody = true)
    suspend fun deleteAccount(
        @Body request: DeleteAccountRequest
    ): Response<ApiResponse<String>>
    
    // ========== Passkey ==========
    
    /**
     * Passkey 로그인 요청 생성
     * GET /auth/passkey/login/request
     * 서버에서 challenge 및 설정을 받아옴
     * @param email 사용자 이메일 (선택사항, 있으면 해당 사용자의 credential ID 포함)
     */
    @GET("auth/passkey/login/request")
    suspend fun getPasskeyLoginRequest(
        @Query("email") email: String? = null
    ): Response<ApiResponse<PasskeyLoginRequestResponse>>
    
    /**
     * Passkey 로그인
     * POST /auth/passkey/login
     * Passkey credential을 서버로 전송
     */
    @POST("auth/passkey/login")
    suspend fun passkeyLogin(@Body request: PasskeyLoginRequest): Response<ApiResponse<Map<String, String>>>
    
    /**
     * Passkey 등록 요청 생성
     * GET /auth/passkey/register/request
     * 서버에서 challenge 및 설정을 받아옴
     */
    @GET("auth/passkey/register/request")
    suspend fun getPasskeyRegisterRequest(
        @Query("email") email: String,
        @Query("displayName") displayName: String = ""
    ): Response<ApiResponse<PasskeyRegisterRequestResponse>>
    
    /**
     * Passkey 등록
     * POST /auth/passkey/register
     * Passkey credential을 서버로 전송하여 등록
     */
    @POST("auth/passkey/register")
    suspend fun passkeyRegister(@Body request: PasskeyRegisterRequest): Response<ApiResponse<String>>
    
    // ========== OTP (이메일 인증) ==========
    
    /**
     * 이메일 중복 확인
     * GET /auth/otp/email/check
     */
    @GET("auth/otp/email/check")
    suspend fun checkEmailDuplicate(
        @Query("email") email: String
    ): Response<ApiResponse<Boolean>>
    
    /**
     * 인증번호 발송 (회원가입용)
     * POST /auth/otp/send
     */
    @POST("auth/otp/send")
    suspend fun sendOtp(@Body request: OtpRequest): Response<ApiResponse<String>>
    
    /**
     * 인증번호 발송 (회원탈퇴용)
     * POST /auth/otp/send/delete-account
     */
    @POST("auth/otp/send/delete-account")
    suspend fun sendOtpForDeleteAccount(@Body request: OtpRequest): Response<ApiResponse<String>>
    
    /**
     * 인증번호 검증
     * POST /auth/otp/verify
     */
    @POST("auth/otp/verify")
    suspend fun verifyOtp(@Body request: OtpRequest): Response<ApiResponse<String>>
    
    /**
     * 이메일 인증 여부 확인
     * GET /auth/otp/status
     */
    @GET("auth/otp/status")
    suspend fun checkEmailVerified(
        @Query("email") email: String
    ): Response<ApiResponse<Boolean>>
    
    // ========== 챗봇 ==========
    
    /**
     * AI 챗봇 질의응답
     * POST /api/chat
     */
    @POST("api/chat")
    suspend fun chat(
        @Header("X-User-Id") userId: String? = null,
        @Body request: ChatRequest
    ): Response<ApiResponse<ChatResponse>>
    
    // ========== 메인 페이지 ==========
    
    /**
     * 메인 페이지 데이터 조회
     * GET /api/main
     */
    @GET("api/main")
    suspend fun getMainPage(
        @Header("X-User-Id") userId: String
    ): Response<ApiResponse<MainPageResponse>>

    /**
     * 사용자 프로필 조회
     * GET /api/profile
     */
    @GET("api/profile")
    suspend fun getUserProfile(
        @Header("X-User-Id") userId: String
    ): Response<ApiResponse<UserProfileResponse>>
    
    // ========== 사용자 활동 로그 ==========
    
    /**
     * 사용자 활동 로그 저장
     * POST /api/activity
     */
    @POST("api/activity")
    suspend fun logActivity(
        @Header("X-User-Id") userId: String? = null,
        @Body request: UserActivityRequest
    ): Response<ApiResponse<Unit>>
    
    // ========== 정책 ==========
    
    /**
     * 활성 정책 목록 조회
     * GET /api/policy/active
     */
    @GET("api/policy/active")
    suspend fun getActivePolicies(
        @Query("userId") userId: String = "test-user",
        @Query("category") category: String? = null
    ): Response<ApiResponse<List<PolicyResponse>>>

    /**
     * 맞춤 정책 추천 목록 조회
     * GET /api/policy/recommended
     */
    @GET("api/policy/recommended")
    suspend fun getRecommendedPolicies(
        @Query("userId") userId: String = "test-user",
        @Query("category") category: String? = null,
        @Query("limit") limit: Int? = null
    ): Response<ApiResponse<List<PolicyResponse>>>
    
    /**
     * 전체 정책 목록 조회
     * GET /api/policy/all
     */
    @GET("api/policy/all")
    suspend fun getAllPolicies(
        @Query("userId") userId: String = "test-user"
    ): Response<ApiResponse<List<PolicyResponse>>>
    
    /**
     * 정책 상세 조회
     * GET /api/policy/{policyId}
     */
    @GET("api/policy/{policyId}")
    suspend fun getPolicyById(
        @Path("policyId") policyId: String,
        @Query("userId") userId: String = "test-user"
    ): Response<ApiResponse<PolicyResponse>>
    
    // ========== 주택 ==========
    
    /**
     * 활성 주택 목록 조회
     * GET /api/housing/active
     */
    @GET("api/housing/active")
    suspend fun getActiveHousing(
        @Header("X-User-Id") userId: String? = null,
        @Query("userIdParam") userIdParam: String? = null
    ): Response<ApiResponse<List<HousingResponse>>>
    
    /**
     * 추천 주택 목록 조회 (위치 기반)
     * GET /api/housing/recommended
     */
    @GET("api/housing/recommended")
    suspend fun getRecommendedHousing(
        @Header("X-User-Id") userId: String? = null,
        @Query("userIdParam") userIdParam: String? = null,
        @Query("lat") lat: Double? = null,
        @Query("lon") lon: Double? = null,
        @Query("radius") radius: Int? = null,
        @Query("limit") limit: Int? = null
    ): Response<ApiResponse<List<HousingResponse>>>
    
    /**
     * 주택 상세 조회
     * GET /api/housing/{housingId}
     */
    @GET("api/housing/{housingId}")
    suspend fun getHousingById(
        @Path("housingId") housingId: String,
        @Header("X-User-Id") userId: String? = null,
        @Query("userIdParam") userIdParam: String? = null,
        @Query("lat") lat: Double? = null,
        @Query("lon") lon: Double? = null
    ): Response<ApiResponse<HousingResponse>>
    
    /**
     * 단지정보 목록 조회
     * GET /api/housing/complexes
     */
    @GET("api/housing/complexes")
    suspend fun getHousingComplexes(
        @Header("X-User-Id") userId: String? = null,
        @Query("userIdParam") userIdParam: String? = null,
        @Query("lat") lat: Double? = null,
        @Query("lon") lon: Double? = null,
        @Query("radius") radius: Int? = null,
        @Query("limit") limit: Int? = null
    ): Response<ApiResponse<List<HousingComplexResponse>>>
    
    /**
     * 공고문 목록 조회
     * GET /api/housing/notices
     */
    @GET("api/housing/notices")
    suspend fun getHousingNotices(
        @Header("X-User-Id") userId: String? = null,
        @Query("userIdParam") userIdParam: String? = null,
        @Query("limit") limit: Int? = null
    ): Response<ApiResponse<List<HousingNoticeResponse>>>
    
    // ========== AI 추천 ==========
    
    /**
     * AI 추천 생성
     * POST /api/ai/recommendations/generate
     */
    @POST("api/ai/recommendations/generate")
    suspend fun generateRecommendations(
        @Header("X-User-Id") userId: String,
        @Query("maxRecommendations") maxRecommendations: Int = 10
    ): Response<ApiResponse<Unit>>

    // ========== 북마크 ==========

    /**
     * 북마크 추가
     * POST /api/bookmarks
     */
    @POST("api/bookmarks")
    suspend fun addBookmark(
        @Header("X-User-Id") userId: String? = null,
        @Body request: BookmarkRequest
    ): Response<ApiResponse<BookmarkResponse>>

    /**
     * 북마크 삭제
     * DELETE /api/bookmarks/{bookmarkId}
     */
    @DELETE("api/bookmarks/{bookmarkId}")
    suspend fun deleteBookmark(
        @Header("X-User-Id") userId: String? = null,
        @Path("bookmarkId") bookmarkId: Int
    ): Response<ApiResponse<Unit>>

    /**
     * 북마크 목록 조회
     * GET /api/bookmarks
     */
    @GET("api/bookmarks")
    suspend fun getBookmarks(
        @Header("X-User-Id") userId: String,
        @Query("contentType") contentType: String? = null
    ): Response<ApiResponse<List<BookmarkResponse>>>

    // ========== 캘린더 ==========

    /**
     * 일정 추가 (알림 설정 시)
     * POST /api/calendar
     */
    @POST("api/calendar")
    suspend fun addCalendarEvent(
        @Header("X-User-Id") userId: String? = null,
        @Body request: CalendarEventRequest
    ): Response<ApiResponse<CalendarEventResponse>>

    /**
     * 일정 조회
     * GET /api/calendar
     */
    @GET("api/calendar")
    suspend fun getCalendarEvents(
        @Header("X-User-Id") userId: String,
        @Query("year") year: Int,
        @Query("month") month: Int
    ): Response<ApiResponse<List<CalendarEventResponse>>>

    /**
     * 일정 삭제
     * DELETE /api/calendar/{eventId}
     */
    @DELETE("api/calendar/{eventId}")
    suspend fun deleteCalendarEvent(
        @Header("X-User-Id") userId: String,
        @Path("eventId") eventId: Long
    ): Response<ApiResponse<Unit>>
}

