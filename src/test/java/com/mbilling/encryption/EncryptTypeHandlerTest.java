package com.mbilling.encryption;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Result;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.datasource.unpooled.UnpooledDataSource;
import org.apache.ibatis.exceptions.PersistenceException;
import org.apache.ibatis.mapping.Environment;
import org.apache.ibatis.session.Configuration;
import org.apache.ibatis.session.SqlSession;
import org.apache.ibatis.session.SqlSessionFactoryBuilder;
import org.apache.ibatis.transaction.jdbc.JdbcTransactionFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/** 실제 MyBatis로 H2(MySQL 모드)에 저장하고 조회한다. */
class EncryptTypeHandlerTest {

    private SqlSession session;

    @AfterEach
    void close() {
        session.close();
    }

    @Test
    void 지정한_컬럼만_암호화해서_저장하고_조회하면_원본이_나온다() throws SQLException {
        CustomerMapper mapper = open(new FakeEncryptor(), true);
        mapper.insert(1, "홍길동", "010-1234-5678");

        assertNotEquals("010-1234-5678", raw("phone"));
        assertEquals("홍길동", raw("name"));
        assertEquals("010-1234-5678", mapper.find(1).phone);
        assertEquals("홍길동", mapper.find(1).name);
    }

    @Test
    void 전환_중인_테이블에서_평문과_암호문을_모두_읽는다() throws SQLException {
        CustomerMapper mapper = open(new FakeEncryptor(), false);
        mapper.insert(1, "평문", "01011112222");
        assertEquals("01011112222", raw("phone"));
        execute("INSERT INTO customer VALUES (2, '암호문', '" + new FakeEncryptor().encrypt("01033334444") + "')");

        assertEquals("01011112222", mapper.find(1).phone);
        assertEquals("01033334444", mapper.find(2).phone);
    }

    @Test
    void null도_저장하고_읽는다() throws SQLException {
        CustomerMapper mapper = open(new FakeEncryptor(), true);
        mapper.insert(1, "번호없음", null);
        assertNull(mapper.find(1).phone);
    }

    @Test
    void 암호화가_실패하면_저장되지_않고_오류에_평문이_없다() throws SQLException {
        CustomerMapper mapper = open(new FakeEncryptor() {
            @Override
            public String encrypt(String plain) {
                return "";
            }
        }, true);

        PersistenceException e = assertThrows(PersistenceException.class,
                () -> mapper.insert(1, "홍길동", "010-1234-5678"));
        for (Throwable t = e; t != null; t = t.getCause()) {
            assertFalse(t.getMessage().contains("010-1234-5678"));
        }
        assertNull(mapper.find(1));
    }

    private CustomerMapper open(Encryptor encryptor, boolean writeEnabled) throws SQLException {
        Configuration configuration = new Configuration(new Environment("test", new JdbcTransactionFactory(),
                new UnpooledDataSource("org.h2.Driver", "jdbc:h2:mem:;MODE=MySQL", "sa", "")));
        configuration.getTypeHandlerRegistry()
                .register(new EncryptTypeHandler(new ColumnEncryptor(encryptor, writeEnabled)));
        configuration.addMapper(CustomerMapper.class);
        session = new SqlSessionFactoryBuilder().build(configuration).openSession();
        execute("CREATE TABLE customer (id INT PRIMARY KEY, name VARCHAR(50), phone VARCHAR(255))");
        return session.getMapper(CustomerMapper.class);
    }

    private void execute(String sql) throws SQLException {
        Connection connection = session.getConnection();
        try (Statement statement = connection.createStatement()) {
            statement.execute(sql);
        }
    }

    private String raw(String column) throws SQLException {
        try (Statement statement = session.getConnection().createStatement();
                ResultSet rs = statement.executeQuery("SELECT " + column + " FROM customer WHERE id = 1")) {
            rs.next();
            return rs.getString(1);
        }
    }

    public static class Customer {
        public int id;
        public String name;
        public String phone;
    }

    public interface CustomerMapper {

        @Insert("INSERT INTO customer (id, name, phone) VALUES (#{id}, #{name}, "
                + "#{phone, typeHandler=com.mbilling.encryption.EncryptTypeHandler})")
        void insert(@Param("id") int id, @Param("name") String name, @Param("phone") String phone);

        @Select("SELECT id, name, phone FROM customer WHERE id = #{id}")
        @Result(column = "phone", property = "phone", typeHandler = EncryptTypeHandler.class)
        Customer find(int id);
    }
}
