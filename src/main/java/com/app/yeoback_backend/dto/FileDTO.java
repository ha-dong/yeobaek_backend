package com.app.yeoback_backend.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

/**
 * tbl_file 한 행. 실제 파일은 {file.upload-dir}/{filePath}/{fileName} 에 있다.
 *  - filePath : 날짜 폴더 (예: 2026/11/20)
 *  - fileName : 저장용 이름 (UUID + 확장자)
 */
@Getter /* 해석: 읽기 메서드, 기능: Lombok 이 칸마다 getXxx() 를 만들어 줌 */ @Setter /* 해석: 쓰기 메서드, 기능: Lombok 이 칸마다 setXxx() 를 만들어 줌 */ @ToString /* 해석: 글자로 바꾸기, 기능: Lombok 이 toString() 을 만들어 줌 (로그에 찍히는 모양) */
@NoArgsConstructor /* 해석: 빈 생성자, 기능: Lombok 이 매개변수 없는 생성자를 만들어 줌 (JSON·MyBatis 가 객체를 만들 때 필요) */
public class FileDTO {
    private Long id;
    private String originalName;
    private String fileName;
    private String filePath;
    private Long fileSize;
    private String createdDatetime;
}
