package com.app.yeoback_backend.mybatis.handler;

import com.app.yeoback_backend.common.enumeration.Status;
import org.apache.ibatis.type.JdbcType;
import org.apache.ibatis.type.MappedTypes;
import org.apache.ibatis.type.TypeHandler;

import java.sql.*;

@MappedTypes(Status.class) /* 해석: 담당 타입, 기능: 이 TypeHandler 가 변환할 자바 타입(enum)을 MyBatis 에 알려 줌 */
public class StatusHandler implements TypeHandler<Status> {
    @Override /* 해석: 재정의, 기능: 부모·인터페이스 메서드를 다시 쓴다고 컴파일러에 알림 (이름이 틀리면 오류로 알려 줌) */
    public void setParameter(PreparedStatement ps, int i, Status parameter, JdbcType jdbcType) throws SQLException {
        ps.setObject(i, parameter.getValue(), Types.OTHER);
    }

    @Override /* 해석: 재정의, 기능: 부모·인터페이스 메서드를 다시 쓴다고 컴파일러에 알림 (이름이 틀리면 오류로 알려 줌) */
    public Status getResult(ResultSet rs, int columnIndex) throws SQLException {
        return switch (rs.getString(columnIndex)) {
            case "active" -> Status.ACTIVE;
            case "suspended" -> Status.SUSPENDED;
            case "withdrawn" -> Status.WITHDRAWN;
            default -> null;
        };
    }

    @Override /* 해석: 재정의, 기능: 부모·인터페이스 메서드를 다시 쓴다고 컴파일러에 알림 (이름이 틀리면 오류로 알려 줌) */
    public Status getResult(ResultSet rs, String columnName) throws SQLException {
        return switch (rs.getString(columnName)) {
            case "active" -> Status.ACTIVE;
            case "suspended" -> Status.SUSPENDED;
            case "withdrawn" -> Status.WITHDRAWN;
            default -> null;
        };
    }

    @Override /* 해석: 재정의, 기능: 부모·인터페이스 메서드를 다시 쓴다고 컴파일러에 알림 (이름이 틀리면 오류로 알려 줌) */
    public Status getResult(CallableStatement cs, int columnIndex) throws SQLException {
        return switch (cs.getString(columnIndex)) {
            case "active" -> Status.ACTIVE;
            case "suspended" -> Status.SUSPENDED;
            case "withdrawn" -> Status.WITHDRAWN;
            default -> null;
        };
    }
}