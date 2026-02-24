package com.example.youth.service;

import com.example.youth.DB.Policy;
import com.example.youth.DB.ActiveStatus;
import com.example.youth.common.ContentType;
import com.example.youth.dto.PolicyResponse;
import com.example.youth.dto.UserProfileResponse;
import com.example.youth.repository.BookmarkRepository;
import com.example.youth.repository.PolicyRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class PolicyService {

    @Autowired
    private PolicyRepository policyRepository;

    @Autowired
    private BookmarkRepository bookmarkRepository;

    @Autowired
    private UserService userService;

    // 정책을 PolicyResponse로 변환 (북마크 여부 포함)
    private PolicyResponse convertToResponse(Policy policy, String userId) {
        boolean isBookmarked = bookmarkRepository
                .findByUser_UserIdAndContentTypeAndContentId(userId, ContentType.policy, policy.getPolicyId())
                .map(bookmark -> bookmark.getIsActive() == ActiveStatus.Y)
                .orElse(false);

        return PolicyResponse.builder()
                .policyId(policy.getPolicyId())
                .title(policy.getTitle())
                .summary(policy.getSummary())
                .category(policy.getCategory())
                .region(policy.getRegion())
                .ageStart(policy.getAgeStart())
                .ageEnd(policy.getAgeEnd())
                .eligibility(policy.getEligibility())
                .applicationStart(policy.getApplicationStart())
                .applicationEnd(policy.getApplicationEnd())
                .link1(policy.getLink1())
                .link2(policy.getLink2())
                .isBookmarked(isBookmarked)
                .build();
    }

    // ID로 정책 조회
    public PolicyResponse getPolicyById(String policyId, String userId) {
        Policy policy = policyRepository.findById(policyId)
                .orElseThrow(() -> new RuntimeException("정책을 찾을 수 없습니다: " + policyId));
        return convertToResponse(policy, userId);
    }

    // 활성 정책 목록 조회
    public List<PolicyResponse> getActivePolicies(String userId) {
        Date currentDate = new Date();
        List<Policy> policies = policyRepository.findActivePolicies(currentDate);
        return policies.stream()
                .map(policy -> convertToResponse(policy, userId))
                .collect(Collectors.toList());
    }

    // 카테고리별 활성 정책 목록 조회
    public List<PolicyResponse> getActivePoliciesByCategory(String category, String userId) {
        Date currentDate = new Date();
        List<Policy> policies = policyRepository.findActivePoliciesByCategory(currentDate, category);
        return policies.stream()
                .map(policy -> convertToResponse(policy, userId))
                .collect(Collectors.toList());
    }

    // 나이에 맞는 정책 조회
    public List<PolicyResponse> getPoliciesByAge(Integer age, String userId) {
        List<Policy> policies = policyRepository.findPoliciesByAge(age);
        return policies.stream()
                .map(policy -> convertToResponse(policy, userId))
                .collect(Collectors.toList());
    }

    // 전체 정책 목록 조회 (테스트용)
    public List<PolicyResponse> getAllPolicies(String userId) {
        List<Policy> policies = policyRepository.findAll();
        return policies.stream()
                .map(policy -> convertToResponse(policy, userId))
                .collect(Collectors.toList());
    }

    /**
     * 사용자 프로필 기반 맞춤 정책 추천 목록 조회
     * - 나이 / 지역 / 관심 카테고리를 최대한 활용하고
     * - 해당 정보가 없는 정책은 "제한 없음"으로 간주하여 완전히 제외하지 않음
     * - 점수 기반 정렬 후 상위 N개만 반환
     */
    public List<PolicyResponse> getPersonalizedPolicies(String userId, String category, Integer limit) {
        try {
            // 1. 사용자 프로필 조회 (없으면 기존 활성 정책 반환)
            UserProfileResponse profile = null;
            try {
                profile = userService.getUserProfile(userId);
            } catch (Exception e) {
                System.err.println("PolicyService: 프로필 조회 중 오류: " + e.getMessage());
                e.printStackTrace();
                // 프로필이 없으면 기존 활성 정책 목록을 그대로 반환
                return (category != null && !category.isEmpty())
                        ? getActivePoliciesByCategory(category, userId)
                        : getActivePolicies(userId);
            }

            // 프로필이 null이면 활성 정책 반환
            if (profile == null) {
                return (category != null && !category.isEmpty())
                        ? getActivePoliciesByCategory(category, userId)
                        : getActivePolicies(userId);
            }

            Integer age = profile.getAge();
            String userRegion = profile.getRegion();
            List<String> profileInterests = profile.getInterests();
            
            // 디버깅: 사용자 지역 정보 로그
            System.out.println("PolicyService: 사용자 지역 정보 - userRegion=" + userRegion);
            
            // interests가 null이면 빈 리스트로 초기화, 불변 리스트일 수 있으므로 가변 리스트로 복사
            final List<String> interests = (profileInterests == null) 
                    ? new java.util.ArrayList<>() 
                    : new java.util.ArrayList<>(profileInterests);

            // 2. 활성 정책(선택 카테고리 포함) 조회
            Date currentDate = new Date();
            List<Policy> activePolicies;
            try {
                if (category != null && !category.isEmpty()) {
                    activePolicies = policyRepository.findActivePoliciesByCategory(currentDate, category);
                } else {
                    activePolicies = policyRepository.findActivePolicies(currentDate);
                }
                
                // activePolicies가 null이면 빈 리스트 반환
                if (activePolicies == null) {
                    activePolicies = new java.util.ArrayList<>();
                } else {
                    // activePolicies가 불변 리스트일 수 있으므로 가변 리스트로 복사
                    activePolicies = new java.util.ArrayList<>(activePolicies);
                }
            } catch (Exception e) {
                System.err.println("PolicyService: 활성 정책 조회 중 오류: " + e.getMessage());
                e.printStackTrace();
                activePolicies = new java.util.ArrayList<>();
            }

            // 3. 점수 계산 + 필터링
            LocalDate today = LocalDate.now();
            // limit이 null이거나 0 이하면 기본값 35개 반환 (30~40개 범위)
            int maxResults = (limit != null && limit > 0) ? limit : 35;

            System.out.println("PolicyService: 활성 정책 개수 = " + activePolicies.size() + ", maxResults = " + maxResults);

            // activePolicies를 가변 리스트로 변환 (불변 리스트일 수 있으므로)
            List<Policy> mutablePolicies = new java.util.ArrayList<>(activePolicies);
            
            return mutablePolicies.stream()
                // 신청 기간이 현재 날짜 기준으로 남아있는 정책만 사용 (마감일이 지난 정책은 제외)
                .filter(policy -> {
                    try {
                        // applicationEnd가 null이면 제외 (마감일이 명시되지 않은 정책은 제외)
                        if (policy.getApplicationEnd() == null) {
                            return false;
                        }
                        // java.sql.Date를 LocalDate로 직접 변환
                        LocalDate endDate = policy.getApplicationEnd().toLocalDate();
                        // 마감일이 오늘 이후인 정책만 포함 (오늘 포함)
                        return !endDate.isBefore(today);
                    } catch (Exception e) {
                        System.err.println("PolicyService: 정책 필터링 중 오류: " + e.getMessage());
                        return false;
                    }
                })
                .map(policy -> {
                    // 기본 점수: 모든 정책에 기본 점수 부여 (다양한 정책 노출)
                    double score = 10.0;

                    // 3-1. 나이 조건: 범위가 명시되어 있으면, 벗어나는 정책은 점수만 낮게 반영
                    Integer ageStart = policy.getAgeStart();
                    Integer ageEnd = policy.getAgeEnd();
                    if (age != null && ageStart != null && ageEnd != null) {
                        if (age >= ageStart && age <= ageEnd) {
                            score += 30.0;
                        } else {
                            // 범위 밖인 경우 약간의 패널티 (완전히 제외하지 않음)
                            score -= 5.0;
                        }
                    } else if (age != null) {
                        // ageStart/ageEnd가 null이면 "모든 연령 가능"으로 보고 보너스 점수
                        score += 15.0;
                    }

                    // 3-2. 지역 점수: 정책 지역이 사용자 지역과 정확히 일치하면 높은 가산점
                    String policyRegion = policy.getRegion();
                    if (userRegion != null) {
                        if (policyRegion != null && !policyRegion.isEmpty()) {
                            // DB에 region이 있는 경우
                            double regionScore = calculateRegionMatchScore(userRegion, policyRegion);
                            score += regionScore;
                        } else {
                            // DB에 region이 null인 경우: 정책 제목(title)에서 지역 추출하여 매칭
                            String policyTitle = policy.getTitle();
                            if (policyTitle != null && !policyTitle.isEmpty()) {
                                String extractedRegion = extractRegionFromTitle(policyTitle);
                                System.out.println("PolicyService: 정책 제목에서 지역 추출 - title=" + policyTitle + ", extractedRegion=" + extractedRegion);
                                if (extractedRegion != null && !extractedRegion.isEmpty()) {
                                    double regionScore = calculateRegionMatchScore(userRegion, extractedRegion);
                                    System.out.println("PolicyService: 지역 매칭 점수 - userRegion=" + userRegion + ", extractedRegion=" + extractedRegion + ", score=" + regionScore);
                                    score += regionScore;
                                } else {
                                    // 제목에서 지역을 추출할 수 없는 경우 패널티
                                    System.out.println("PolicyService: 정책 제목에서 지역 추출 실패 - title=" + policyTitle);
                                    score -= 10.0;
                                }
                            } else {
                                // 제목도 없는 경우 큰 패널티
                                score -= 20.0;
                            }
                        }
                    } else if (policyRegion != null && (policyRegion.equals("전국") || policyRegion.equals("전체"))) {
                        // 지역 정보가 없지만 전국 정책인 경우 (낮은 점수)
                        score += 5.0;
                    }

                    // 3-3. 관심 카테고리 점수
                    String policyCategory = policy.getCategory();
                    if (interests != null && !interests.isEmpty() && policyCategory != null) {
                        try {
                            if (interests.contains(policyCategory)) {
                                score += 20.0;
                            }
                        } catch (Exception e) {
                            // interests 조회 중 오류 발생 시 무시하고 계속 진행
                            System.err.println("PolicyService: 관심 카테고리 점수 계산 중 오류: " + e.getMessage());
                        }
                    }

                    // 3-4. 마감 임박 가중치 (미래일 경우에만)
                    if (policy.getApplicationEnd() != null) {
                        // java.sql.Date를 LocalDate로 직접 변환
                        LocalDate endDate = policy.getApplicationEnd().toLocalDate();
                        long daysUntilEnd = ChronoUnit.DAYS.between(today, endDate);
                        if (daysUntilEnd >= 0) {
                            // 마감이 가까울수록 조금 더 높은 점수 (최대 +10, 최소 0)
                            double deadlineScore = Math.max(0.0, 10.0 - Math.min(daysUntilEnd, 10));
                            score += deadlineScore;
                        }
                    }

                    // 최소 점수 보장 (음수 방지)
                    score = Math.max(0.0, score);

                    return new ScoredPolicy(policy, score);
                })
                // 점수가 0이라도, 사용자에게 노출될 수 있도록 그대로 둠
                .sorted(Comparator
                        .comparingDouble((ScoredPolicy sp) -> sp.getScore()).reversed()
                        .thenComparing((ScoredPolicy sp) -> {
                            try {
                                java.sql.Date end = sp.policy.getApplicationEnd();
                                if (end == null) {
                                    return LocalDate.MAX;
                                }
                                // java.sql.Date를 LocalDate로 직접 변환
                                return end.toLocalDate();
                            } catch (Exception e) {
                                return LocalDate.MAX;
                            }
                        }))
                .limit(maxResults)
                .map(scored -> {
                    try {
                        return convertToResponse(scored.policy, userId);
                    } catch (Exception e) {
                        System.err.println("PolicyService: 정책 변환 중 오류 (policyId: " + scored.policy.getPolicyId() + "): " + e.getMessage());
                        e.printStackTrace();
                        return null;
                    }
                })
                .filter(response -> response != null)
                .collect(Collectors.toCollection(java.util.ArrayList::new));
        } catch (Exception e) {
            System.err.println("PolicyService: getPersonalizedPolicies 전체 오류: " + e.getMessage());
            e.printStackTrace();
            throw e;
        }
    }

    /**
     * 지역 매칭 점수 계산
     * 사용자 지역과 정책 지역을 비교하여 정확한 매칭 점수 반환
     * 
     * @param userRegion 사용자 지역 (예: "경기도 김포시")
     * @param policyRegion 정책 지역 (예: "경기도", "김포시", "경기도 김포시")
     * @return 지역 매칭 점수 (높을수록 더 정확한 매칭)
     */
    private double calculateRegionMatchScore(String userRegion, String policyRegion) {
        if (userRegion == null || policyRegion == null) {
            return 0.0;
        }
        
        // 전국 정책은 낮은 점수
        if (policyRegion.equals("전국") || policyRegion.equals("전체")) {
            return 5.0;
        }
        
        // 정확히 일치하는 경우 최고 점수
        if (userRegion.equals(policyRegion)) {
            return 100.0; // 지역 우선순위 확보를 위해 매우 높은 점수
        }
        
        // 사용자 지역에서 시/도 추출 (예: "경기도 김포시" -> "경기도")
        String userProvince = extractProvince(userRegion);
        String userCity = extractCity(userRegion);
        
        // 정책 지역에서 시/도 추출
        String policyProvince = extractProvince(policyRegion);
        String policyCity = extractCity(policyRegion);
        
        // 시/군/구 단위로 정확히 일치 (예: "김포시" == "김포시")
        if (userCity != null && policyCity != null && userCity.equals(policyCity)) {
            return 100.0; // 최고 점수
        }
        
        // 시/도 단위로 일치 (예: "경기도" == "경기도")
        if (userProvince != null && policyProvince != null && userProvince.equals(policyProvince)) {
            // 같은 도/시 내의 다른 시/군/구인 경우 중간 점수
            return 50.0;
        }
        
        // 포함 관계 확인 (예: "경기도 김포시" contains "김포시")
        if (userRegion.contains(policyRegion) || policyRegion.contains(userRegion)) {
            // 부분 일치인 경우 낮은 점수
            return 30.0;
        }
        
        // 전혀 일치하지 않는 경우 큰 패널티
        return -50.0;
    }
    
    /**
     * 정책 제목에서 지역 정보 추출
     * 예: "경기도 김포시 청년 주거 지원 정책" -> "경기도 김포시"
     *     "서울시 청년 일자리 지원" -> "서울시"
     *     "거제시 청년 정책" -> "거제시"
     */
    private String extractRegionFromTitle(String title) {
        if (title == null || title.isEmpty()) {
            return null;
        }
        
        // 한국의 시/도 목록 (긴 것부터 매칭해야 함)
        String[] provinces = {
            "서울특별시", "부산광역시", "대구광역시", "인천광역시", "광주광역시", 
            "대전광역시", "울산광역시", "세종특별자치시", "제주특별자치도",
            "경상북도", "경상남도", "전라북도", "전라남도", "충청북도", "충청남도",
            "경기도", "강원도"
        };
        
        String extractedRegion = null;
        int bestMatchIndex = -1;
        String bestMatchProvince = null;
        
        // 1단계: 시/도 추출 (가장 긴 매칭 우선)
        for (String province : provinces) {
            int index = title.indexOf(province);
            if (index >= 0) {
                // 더 긴 매칭을 우선 선택
                if (bestMatchIndex < 0 || province.length() > bestMatchProvince.length()) {
                    bestMatchIndex = index;
                    bestMatchProvince = province;
                    extractedRegion = province;
                }
            }
        }
        
        // 2단계: 시/군/구 추출 (시/도 다음에 오는 시/군/구)
        if (extractedRegion != null && bestMatchIndex >= 0) {
            String afterProvince = title.substring(bestMatchIndex + extractedRegion.length());
            afterProvince = afterProvince.trim();
            
            // 공백이나 특수문자로 분리
            String[] words = afterProvince.split("[\\s\\[\\]()【】]+");
            for (String word : words) {
                if (word.isEmpty()) continue;
                // 시, 군, 구로 끝나는 경우 (단, "도"로 끝나지 않는 경우)
                if ((word.endsWith("시") || word.endsWith("군") || word.endsWith("구")) 
                        && !word.endsWith("도")) {
                    extractedRegion = extractedRegion + " " + word;
                    break;
                }
            }
        } else {
            // 시/도를 찾지 못한 경우, 시/군/구만 찾기
            String[] words = title.split("[\\s\\[\\]()【】]+");
            for (String word : words) {
                if (word.isEmpty()) continue;
                // 시, 군, 구로 끝나는 경우 (단, "도"로 끝나지 않는 경우)
                if ((word.endsWith("시") || word.endsWith("군") || word.endsWith("구")) 
                        && !word.endsWith("도")) {
                    extractedRegion = word;
                    break;
                }
            }
        }
        
        return extractedRegion;
    }
    
    /**
     * 지역 문자열에서 시/도 추출
     * 예: "경기도 김포시" -> "경기도"
     */
    private String extractProvince(String region) {
        if (region == null || region.isEmpty()) {
            return null;
        }
        
        // 공백으로 분리
        String[] parts = region.split("\\s+");
        if (parts.length > 0) {
            String firstPart = parts[0];
            // "도", "시"로 끝나는 경우 (예: "경기도", "서울특별시")
            if (firstPart.endsWith("도") || firstPart.endsWith("시")) {
                return firstPart;
            }
        }
        return null;
    }
    
    /**
     * 지역 문자열에서 시/군/구 추출
     * 예: "경기도 김포시" -> "김포시"
     */
    private String extractCity(String region) {
        if (region == null || region.isEmpty()) {
            return null;
        }
        
        // 공백으로 분리
        String[] parts = region.split("\\s+");
        if (parts.length > 1) {
            // 두 번째 부분이 시/군/구일 가능성이 높음
            String secondPart = parts[1];
            if (secondPart.endsWith("시") || secondPart.endsWith("군") || secondPart.endsWith("구")) {
                return secondPart;
            }
        } else if (parts.length == 1) {
            // 한 단어인 경우 (예: "김포시")
            String singlePart = parts[0];
            if (singlePart.endsWith("시") || singlePart.endsWith("군") || singlePart.endsWith("구")) {
                // "도"로 끝나지 않는 경우 (시/군/구)
                if (!singlePart.endsWith("도")) {
                    return singlePart;
                }
            }
        }
        return null;
    }

    /**
     * 내부 사용용 점수 래퍼 클래스
     */
    private static class ScoredPolicy {
        private final Policy policy;
        private final double score;

        private ScoredPolicy(Policy policy, double score) {
            this.policy = policy;
            this.score = score;
        }

        public double getScore() {
            return score;
        }
    }
}

