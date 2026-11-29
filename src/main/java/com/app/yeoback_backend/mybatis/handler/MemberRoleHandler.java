package com.app.yeoback_backend.mybatis.handler;

import com.app.yeoback_backend.common.enumeration.MemberRole;
import org.apache.ibatis.type.BaseTypeHandler;
import org.apache.ibatis.type.JdbcType;
import org.apache.ibatis.type.MappedTypes;

import java.sql.CallableStatement;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;

/**
 * 회원 권한(member_role) ↔ PostgreSQL enum 변환.
 * DB에는 소문자 값(MemberRole.getValue())으로 저장한다.
 * BaseTypeHandler 를 상속해서 null 값은 MyBatis 가 알아서 처리한다.
 */
@MappedTypes(MemberRole.class) /* 해석: 담당 타입, 기능: 이 TypeHandler 가 변환할 자바 타입(enum)을 MyBatis 에 알려 줌 */
public class MemberRoleHandler extends BaseTypeHandler<MemberRole> {
    @Override /* 해석: 재정의, 기능: 부모·인터페이스 메서드를 다시 쓴다고 컴파일러에 알림 (이름이 틀리면 오류로 알려 줌) */
    public void setNonNullParameter(PreparedStatement ps, int i, MemberRole parameter, JdbcType jdbcType) throws SQLException {
        // Types.OTHER: PostgreSQL enum 컬럼에 문자열을 넣을 때 필요
        ps.setObject(i, parameter.getValue(), Types.OTHER);
    }

    @Override /* 해석: 재정의, 기능: 부모·인터페이스 메서드를 다시 쓴다고 컴파일러에 알림 (이름이 틀리면 오류로 알려 줌) */
    public MemberRole getNullableResult(ResultSet rs, String columnName) throws SQLException {
        return toEnum(rs.getString(columnName));
    }

    @Override /* 해석: 재정의, 기능: 부모·인터페이스 메서드를 다시 쓴다고 컴파일러에 알림 (이름이 틀리면 오류로 알려 줌) */
    public MemberRole getNullableResult(ResultSet rs, int columnIndex) throws SQLException {
        return toEnum(rs.getString(columnIndex));
    }

    @Override /* 해석: 재정의, 기능: 부모·인터페이스 메서드를 다시 쓴다고 컴파일러에 알림 (이름이 틀리면 오류로 알려 줌) */
    public MemberRole getNullableResult(CallableStatement cs, int columnIndex) throws SQLException {
        return toEnum(cs.getString(columnIndex));
    }

    private MemberRole toEnum(String value) {
        return value == null ? null : MemberRole.getMemberRole(value);
    }
}
