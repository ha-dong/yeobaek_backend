/**
 * 여백 인증메일 발송 (Google Apps Script 웹 앱)
 *  Render 무료 서버는 메일 포트(587)가 막혀 있어서, 백엔드가 HTTPS 로 이 스크립트에 발송을 부탁한다.
 *  비밀값은 코드에 적지 않는다 → 프로젝트 설정 > 스크립트 속성 의 MAIL_TOKEN (백엔드 MAIL_RELAY_TOKEN 과 같은 값)
 *  메일 문장은 여기서 만든다 → 토큰이 새어 나가도 인증코드 메일 말고는 보낼 수 없다
 */
function doPost(e) {
  try {
    const token = PropertiesService.getScriptProperties().getProperty('MAIL_TOKEN');
    const req = JSON.parse(e.postData.contents);

    if (!token || req.token !== token) return reply_('unauthorized');
    if (!/^[^\s@,;<>]+@[^\s@,;<>]+\.[^\s@,;<>]+$/.test(req.to || '')) return reply_('invalid_email'); // 받는 사람은 한 명만
    if (!/^[0-9A-Z]{4,10}$/.test(req.code || '')) return reply_('invalid_code');
    if (!/^[가-힣 ]{1,20}$/.test(req.title || '')) return reply_('invalid_title');
    const minutes = Number(req.minutes);
    if (!(minutes >= 1 && minutes <= 60)) return reply_('invalid_minutes');
    if (MailApp.getRemainingDailyQuota() < 1) return reply_('quota_exceeded'); // 개인 Gmail 은 하루 100명

    MailApp.sendEmail(
      req.to,
      '[여백] ' + req.title + ' 인증코드',
      '[여백] ' + req.title + ' 인증코드는 [' + req.code + '] 입니다.\n' + minutes + '분 안에 입력해 주세요.',
      { name: '여백' }
    );
    return reply_(null);
  } catch (err) {
    console.error(err);
    return reply_('send_failed');
  }
}

function reply_(error) {
  return ContentService
    .createTextOutput(JSON.stringify({ ok: !error, error: error }))
    .setMimeType(ContentService.MimeType.JSON);
}

/** 처음 한 번 직접 실행: 메일 권한을 허용하고 준비 상태를 확인한다 (메일은 보내지 않음) */
function checkSetup() {
  const token = PropertiesService.getScriptProperties().getProperty('MAIL_TOKEN');
  console.log('MAIL_TOKEN: ' + (token ? '있음' : '없음 → 스크립트 속성에 추가하세요'));
  console.log('오늘 보낼 수 있는 메일: ' + MailApp.getRemainingDailyQuota() + '통');
}
