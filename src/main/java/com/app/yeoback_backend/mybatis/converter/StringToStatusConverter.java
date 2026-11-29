package com.app.yeoback_backend.mybatis.converter;

import com.app.yeoback_backend.common.enumeration.Status;
import org.springframework.core.convert.converter.Converter;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

//    화면에서 받은 문자열을 Enum으로 변환
@Component /* 해석: 구성 요소(일반 직원), 기능: 이 클래스를 Bean 으로 등록 → 다른 곳에 주입됨 */
public class StringToStatusConverter implements Converter<String, Status> {
    @Override /* 해석: 재정의, 기능: 부모·인터페이스 메서드를 다시 쓴다고 컴파일러에 알림 (이름이 틀리면 오류로 알려 줌) */
    public Status convert(@NonNull /* 해석: null 아님, 기능: 이 값에는 null 이 오지 않는다고 표시 (IDE·도구가 검사와 경고에 씀) */ String source) {
        Map<String, Status> statusMap =
                Stream.of(Status.values())
                        .collect(Collectors.toMap(Status::getValue, Function.identity()));

        return statusMap.get(source);
    }
}
