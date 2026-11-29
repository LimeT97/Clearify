package tuke.sk.clearify.persistence;
import javax.sql.DataSource;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.flywaydb.core.Flyway;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.DependsOn;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.JdbcTransactionManager;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import org.springframework.transaction.support.TransactionTemplate;
@Configuration
@ConditionalOnProperty(name="clearify.database.enabled",havingValue="true")
@EnableConfigurationProperties(DatabaseSettings.class)
@EnableTransactionManagement
public class DatabaseConfiguration {
 @Bean(destroyMethod="close") DataSource clearifyDataSource(DatabaseSettings settings){
  var pool=new HikariConfig();pool.setJdbcUrl(settings.url());pool.setUsername(settings.username());pool.setPassword(settings.password());
  pool.setMaximumPoolSize(8);pool.setConnectionTimeout(5000);pool.setPoolName("clearify-database");return new HikariDataSource(pool);
 }
 @Bean(initMethod="migrate") Flyway clearifyMigrations(DataSource source){
  return Flyway.configure().dataSource(source).locations("classpath:db/migration").cleanDisabled(true).load();
 }
 @Bean @DependsOn("clearifyMigrations") JdbcClient jdbcClient(DataSource source){return JdbcClient.create(source);}
 @Bean PlatformTransactionManager transactionManager(DataSource source){return new JdbcTransactionManager(source);}
 @Bean TransactionTemplate transactions(PlatformTransactionManager manager){return new TransactionTemplate(manager);}
}
