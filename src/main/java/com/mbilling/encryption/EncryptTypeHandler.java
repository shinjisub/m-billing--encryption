package com.mbilling.encryption;

import java.sql.CallableStatement;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import org.apache.ibatis.type.BaseTypeHandler;
import org.apache.ibatis.type.JdbcType;
import org.apache.ibatis.type.MappedTypes;

/**
 * 매퍼에서 typeHandler로 지정한 컬럼만 암호화한다.
 *
 * MappedTypes가 없으면 MyBatis가 이 핸들러를 모든 String 컬럼에 적용한다.
 * 실제로 쓰이지 않는 타입(자기 자신)에 묶어서 막는다.
 */
@MappedTypes(EncryptTypeHandler.class)
public class EncryptTypeHandler extends BaseTypeHandler<String> {

    private final ColumnEncryptor columnEncryptor;

    public EncryptTypeHandler(ColumnEncryptor columnEncryptor) {
        this.columnEncryptor = columnEncryptor;
    }

    @Override
    public void setNonNullParameter(PreparedStatement ps, int i, String value, JdbcType jdbcType) throws SQLException {
        ps.setString(i, columnEncryptor.toColumn(value));
    }

    @Override
    public String getNullableResult(ResultSet rs, String columnName) throws SQLException {
        return columnEncryptor.fromColumn(rs.getString(columnName));
    }

    @Override
    public String getNullableResult(ResultSet rs, int columnIndex) throws SQLException {
        return columnEncryptor.fromColumn(rs.getString(columnIndex));
    }

    @Override
    public String getNullableResult(CallableStatement cs, int columnIndex) throws SQLException {
        return columnEncryptor.fromColumn(cs.getString(columnIndex));
    }
}
