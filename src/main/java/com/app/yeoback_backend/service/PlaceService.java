// [지도] //추가 카카오api 넣어야함
// 주소록 담당 직원: 이미 적힌 장소면 그 번호를, 처음 보는 장소면 새로 적고 번호를 돌려줘요.
package com.app.yeoback_backend.service;

import com.app.yeoback_backend.common.exception.ApiException; // 상태코드 + 안내 문구를 화면에 전달
import com.app.yeoback_backend.dto.map.PlaceDTO;
import com.app.yeoback_backend.repository.PlaceDAO;
import lombok.RequiredArgsConstructor;                           // final 필드를 채우는 생성자 자동 생성
import org.springframework.http.HttpStatus;                      // 400 같은 상태코드 이름표
import org.springframework.stereotype.Service;                   // "규칙 담당" 이라고 Spring 에 등록
import org.springframework.transaction.annotation.Transactional; // DB 작업을 한 묶음으로 (실패하면 되돌림)

import java.util.List;

@Service /* 해석: 서비스(업무 직원), 기능: 이 클래스를 업무 담당 Bean 으로 등록 → 다른 곳에 주입됨 */
@RequiredArgsConstructor /* 해석: 필수 칸 생성자, 기능: Lombok 이 final 칸을 받는 생성자를 만들어 줌 → Spring 이 Bean 을 주입 */
@Transactional /* 해석: 트랜잭션(한 묶음), 기능: 안의 DB 작업을 한 묶음으로 — RuntimeException 이 나면 전부 되돌림 */
public class PlaceService {
    private final PlaceDAO placeDAO;

    public PlaceDTO save(PlaceDTO place) {
        if (!"kakao".equals(place.getProvider()) && !"google".equals(place.getProvider())) {
            throw invalid("지도 종류가 올바르지 않아요.");
        }
        if (isEmptyOrTooLong(place.getName()) || isEmptyOrTooLong(place.getAddress())) {
            throw invalid("장소 이름과 주소를 확인해 주세요.");
        }
        if (outOfRange(place.getLat(), 90) || outOfRange(place.getLng(), 180)) {
            throw invalid("장소 좌표가 올바르지 않아요.");
        }

        String providerId = place.getProviderPlaceId();
        if (providerId != null && providerId.length() > 255) throw invalid("장소 번호가 너무 길어요.");
        if (providerId != null && providerId.isBlank()) place.setProviderPlaceId(null); // "" 끼리 같은 장소로 묶이지 않게

        Long id = placeDAO.saveIfAbsent(place);
        if (id == null) id = placeDAO.findId(place.getProvider(), place.getProviderPlaceId()); // 이미 있던 장소

        // 보낸 값이 아니라 DB 에 저장되어 있는 값을 돌려줌
        return placeDAO.findByIds(List.of(id)).get(0);
    }

    @Transactional(readOnly = true) /* 해석: 트랜잭션(한 묶음), 기능: 안의 DB 작업을 한 묶음으로 — RuntimeException 이 나면 전부 되돌림 */ // 읽기만 함
    public List<PlaceDTO> getPlaces(List<Long> ids) {
        if (ids.size() > 200) throw invalid("장소는 한 번에 200곳까지 볼 수 있어요.");
        return ids.isEmpty() ? List.of() : placeDAO.findByIds(ids);
    }

    private boolean isEmptyOrTooLong(String value) {
        return value == null || value.isBlank() || value.length() > 255;
    }

    private boolean outOfRange(Double value, int limit) {
        return value == null || !Double.isFinite(value) || Math.abs(value) > limit;
    }

    private ApiException invalid(String message) {
        return new ApiException(HttpStatus.BAD_REQUEST, "invalid", message);
    }
}
