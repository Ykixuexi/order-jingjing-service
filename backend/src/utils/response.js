// 统一 JSON 返回结构
// 所有 API 返回 { code, message, data }
// code=0 表示成功，非 0 表示错误

function success(res, data = null, message = 'ok', statusCode = 200) {
  return res.status(statusCode).json({
    code: 0,
    message,
    data,
  });
}

function fail(res, message = '服务器错误', statusCode = 500, code = -1) {
  return res.status(statusCode).json({
    code,
    message,
    data: null,
  });
}

module.exports = { success, fail };
