package com.app.yeoback_backend.mybatis.handler;

import com.app.yeoback_backend.common.enumeration.PostCategory;
import org.apache.ibatis.type.JdbcType;
import org.apache.ibatis.type.MappedTypes;
import org.apache.ibatis.type.TypeHandler;

import java.sql.*;

// 자유게시판 글 분류 (DB: post_category)
@MappedTypes(PostCategory.class)
public class PostCategoryHandler implements TypeHandler<PostCategory> {
    @Override
    public void setParameter(PreparedStatement ps, int i, PostCategory parameter, JdbcType jdbcType) throws SQLException {
        if (parameter == null) {
            ps.setNull(i, Types.OTHER);
            return;
        }
        ps.setObject(i, parameter.getValue(), Types.OTHER);
    }

    @Override
    public PostCategory getResult(ResultSet rs, int columnIndex) throws SQLException {
        return PostCategory.getPostCategory(rs.getString(columnIndex));
    }

    @Override
    public PostCategory getResult(ResultSet rs, String columnName) throws SQLException {
        return PostCategory.getPostCategory(rs.getString(columnName));
    }

    @Override
    public PostCategory getResult(CallableStatement cs, int columnIndex) throws SQLException {
        return PostCategory.getPostCategory(cs.getString(columnIndex));
    }
}
