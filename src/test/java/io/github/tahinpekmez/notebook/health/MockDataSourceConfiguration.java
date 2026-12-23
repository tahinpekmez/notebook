package io.github.tahinpekmez.notebook.health;

import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.SQLException;

import javax.sql.DataSource;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;

/** Testler gerçek bir veritabanına bağlanmasın diye DataSource'u mock'lar. */
@TestConfiguration
class MockDataSourceConfiguration {

    @Bean
    DataSource dataSource() {
        return mock(DataSource.class);
    }

    static Connection healthyConnection() throws SQLException {
        DatabaseMetaData metaData = mock(DatabaseMetaData.class);
        given(metaData.getDatabaseProductName()).willReturn("PostgreSQL");
        Connection connection = mock(Connection.class);
        given(connection.getMetaData()).willReturn(metaData);
        given(connection.isValid(anyInt())).willReturn(true);
        return connection;
    }
}
