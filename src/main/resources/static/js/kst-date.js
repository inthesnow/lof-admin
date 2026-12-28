// 한국 시간(KST) 기준 'YYYY-MM-DD'.
// toISOString()·valueAsDate는 UTC라 KST 0~9시엔 하루 전이 되고, 로컬 자정으로 만든 날짜(new Date(y, m, 1))는
// 시각과 무관하게 전날로 바뀐다. 서버는 KST(LocalDate.now()/CURDATE())를 쓰므로 화면 날짜는 이 함수로만 만든다.
function kstDate(d) {
    return new Date((d ? d.getTime() : Date.now()) + 9 * 3600 * 1000).toISOString().slice(0, 10);
}
