package kr.jipsee.batch.law;

import java.time.Duration;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("jipsee.law")
public record LawProperties(Api api, List<LawTarget> targets) {

    public record Api(String oc, String baseUrl, Duration connectTimeout, Duration readTimeout) {
        @Override
        public String toString() {
            return "Api[oc=***, baseUrl=" + baseUrl + ", connectTimeout=" + connectTimeout + ", readTimeout="
                    + readTimeout + "]";
        }
    }

    public record LawTarget(String id, Integer articleFrom, Integer articleTo) {
        public boolean includes(int articleNumber) {
            return (articleFrom == null || articleNumber >= articleFrom)
                    && (articleTo == null || articleNumber <= articleTo);
        }
    }
}
