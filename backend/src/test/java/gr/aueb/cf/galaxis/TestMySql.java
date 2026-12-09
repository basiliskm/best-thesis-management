package gr.aueb.cf.galaxis;

import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.utility.DockerImageName;

public final class TestMySql {
    private TestMySql() {
    }

    public static MySQLContainer<?> container() {
        return new MySQLContainer<>(DockerImageName.parse("mysql:8.0"))
                .withCommand("--character-set-server=utf8mb4", "--collation-server=utf8mb4_0900_ai_ci",
                        "--log-bin-trust-function-creators=1");
    }
}
