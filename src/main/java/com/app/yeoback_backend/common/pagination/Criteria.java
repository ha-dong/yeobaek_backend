package com.app.yeoback_backend.common.pagination;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

@Setter /* 해석: 쓰기 메서드, 기능: Lombok 이 칸마다 setXxx() 를 만들어 줌 */
@Getter /* 해석: 읽기 메서드, 기능: Lombok 이 칸마다 getXxx() 를 만들어 줌 */
@ToString /* 해석: 글자로 바꾸기, 기능: Lombok 이 toString() 을 만들어 줌 (로그에 찍히는 모양) */
@NoArgsConstructor /* 해석: 빈 생성자, 기능: Lombok 이 매개변수 없는 생성자를 만들어 줌 (JSON·MyBatis 가 객체를 만들 때 필요) */
public class Criteria {
    private int page;
    private int pageCount;
    private int startPage;
    private int endPage;
    private int rowCount;
    private int realEnd;
    private int offset;
    private int count;
    private boolean hasMore;

    public Criteria(int page, int total) {
        rowCount = 10;
        pageCount = 10;
        count = rowCount + 1;
        this.page = Math.max(1, page);
        offset = (page - 1) * rowCount;
        endPage = (int) (Math.ceil(page / (double) pageCount) * pageCount);
        startPage = endPage - pageCount + 1;
        realEnd = (int) (Math.ceil(total / (double) rowCount));
        endPage = Math.min(endPage, realEnd);
        endPage = Math.max(1, endPage);
        hasMore = this.page < realEnd;
    }
}
