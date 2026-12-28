# m-billing--encryption

휴대폰·계좌번호 컬럼을 암호화하는 공통 JAR. 각 서비스는 이 JAR를 붙이고 매퍼에서 암호화할 컬럼만 지정한다.
Java 8 이상, MyBatis 3.5 기준.

| 클래스 | 역할 |
|---|---|
| `Encryptor` | 솔루션(큐브원) 호출부. **실제 구현체는 아직 없다** |
| `ColumnEncryptor` | 저장/조회 규칙. 평문·암호문을 모두 읽고, 이상한 결과는 예외로 막는다 |
| `EncryptTypeHandler` | MyBatis 연결. 매퍼에서 지정한 컬럼에만 적용된다 |

## 서비스에 붙이기

1. `Encryptor`를 큐브원 API로 구현한다. 오류 코드는 `EncryptionException`으로 바꿔 던진다.
2. 핸들러를 등록한다. 등록을 빠뜨리면 매퍼를 읽을 때 오류가 난다.

```java
ColumnEncryptor columnEncryptor = new ColumnEncryptor(encryptor, writeEnabled); // writeEnabled는 서비스 설정값
configuration.getTypeHandlerRegistry().register(new EncryptTypeHandler(columnEncryptor));
```

3. 매퍼에서 컬럼을 지정한다. 조회는 `resultType`이 아니라 `resultMap`을 써야 복호화된다.

```xml
<resultMap id="customer" type="Customer" autoMapping="true">
    <result column="phone" property="phone" typeHandler="com.mbilling.encryption.EncryptTypeHandler"/>
</resultMap>

INSERT INTO customer (phone)
VALUES (#{phone, typeHandler=com.mbilling.encryption.EncryptTypeHandler})
```

배치는 `columnEncryptor.toColumn(phone)`을 직접 부르고 결과를 벌크 INSERT한다.

## 전환 순서

1. 암호문 길이에 맞게 컬럼을 늘린다.
2. 번호 형식이 아닌 기존 값을 찾아 정리한다. 남아 있으면 암호문으로 보고 복호화하다 오류가 난다.
   `SELECT COUNT(*) FROM customer WHERE phone REGEXP '[^0-9+() -]'`
3. 같은 DB를 쓰는 모든 서비스에 `writeEnabled=false`로 배포한다.
4. 서비스별로 `writeEnabled=true`로 바꾼다.
5. 기존 평문을 배치로 암호화한다.

## 제한

- 숫자와 `+ ( ) - 공백`으로만 된 값을 평문으로 본다. 이름·주소처럼 글자가 들어가는 컬럼에는 쓸 수 없다.
- 암호화한 컬럼은 `LIKE`와 뒤 4자리 검색이 안 된다. 전체 일치 검색은 같은 값이 항상 같은 암호문이 될 때만 된다.
  전환 중에는 평문과 암호문이 섞여 있어 둘 다 조건에 넣어야 한다.
