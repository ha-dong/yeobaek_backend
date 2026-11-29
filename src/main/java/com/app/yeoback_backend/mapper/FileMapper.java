package com.app.yeoback_backend.mapper;

import com.app.yeoback_backend.dto.FileDTO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List; // 사진 여러 장
import java.util.Optional;

@Mapper /* 해석: MyBatis 매퍼, 기능: 같은 이름 XML 의 SQL 과 연결된 구현을 자동으로 만들어 Bean 등록 */
public interface FileMapper {
    // 파일 정보 저장 (id 생성)
    void insert(FileDTO file);
    Optional<FileDTO> selectById(Long id);
    void deleteById(Long id);

    // 회원 프로필 이미지 (tbl_file_member)
    void insertMemberFile(@Param("fileId") /* 해석: 파라미터 이름, 기능: XML SQL 에서 #{이름} 으로 부를 수 있게 이름을 붙임 */ Long fileId, @Param("memberId") /* 해석: 파라미터 이름, 기능: XML SQL 에서 #{이름} 으로 부를 수 있게 이름을 붙임 */ Long memberId);
    Optional<FileDTO> selectMemberFile(Long memberId);
    void deleteMemberFile(Long fileId);

    void insertTogetherFile(@Param("fileId") /* 해석: 파라미터 이름, 기능: XML SQL 에서 #{이름} 으로 부를 수 있게 이름을 붙임 */ Long fileId, @Param("togetherId") /* 해석: 파라미터 이름, 기능: XML SQL 에서 #{이름} 으로 부를 수 있게 이름을 붙임 */ Long togetherId); // 사진 ↔ 모임 연결 (tbl_file_together) → TogetherService.addPhotos
    List<FileDTO> selectTogetherFiles(Long togetherId); // 모임 사진 목록 → 상세 photoIds · 10장 넘는지 세기
}
