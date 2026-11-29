package com.app.yeoback_backend.controller.file;

import com.app.yeoback_backend.dto.FileDTO;
import com.app.yeoback_backend.mapper.FileMapper;
import com.app.yeoback_backend.service.FileStorageService;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.TimeUnit;

/**
 * 저장된 이미지 보여 주기: GET /api/files/{id}
 * 프로필 사진은 다른 회원도 보는 이미지라 로그인 없이 열린다 (SecurityConfig permitAll).
 * 파일 이름은 UUID 이고 사진을 바꾸면 id 도 바뀌므로 브라우저가 오래 캐시해도 된다.
 */
@RestController /* 해석: REST 컨트롤러(안내 데스크), 기능: @Controller+@ResponseBody → 메서드가 돌려준 값을 JSON 으로 화면에 보냄 */
@RequestMapping("/api/files") /* 해석: 요청 주소 연결, 기능: 이 클래스의 모든 주소 앞에 공통으로 붙는 주소 */
@RequiredArgsConstructor /* 해석: 필수 칸 생성자, 기능: Lombok 이 final 칸을 받는 생성자를 만들어 줌 → Spring 이 Bean 을 주입 */
public class FileController {
    private final FileMapper fileMapper;
    private final FileStorageService fileStorageService;

    @GetMapping("/{id}") /* 해석: GET 주소 연결, 기능: GET(보기) 요청이 이 주소로 오면 이 메서드 실행 */
    public ResponseEntity<Resource> getFile(@PathVariable /* 해석: 주소 속 변수, 기능: 주소의 {이름} 자리 값을 꺼내 이 매개변수에 넣음 */ Long id) {
        FileDTO file = fileMapper.selectById(id).orElse(null);
        if (file == null) return ResponseEntity.notFound().build();

        Path path = fileStorageService.pathOf(file);
        if (!Files.isReadable(path)) return ResponseEntity.notFound().build();

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(fileStorageService.contentTypeOf(file)))
                .cacheControl(CacheControl.maxAge(30, TimeUnit.DAYS).cachePublic())
                .body(new FileSystemResource(path));
    }
}
