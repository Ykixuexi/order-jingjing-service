const { Pool } = require('pg');
const mysql = require('mysql2/promise');

async function testPostgres() {
  const p = new Pool({ connectionString: 'postgresql://postgres:123456@127.0.0.1:5432/postgres' });
  try {
    await p.query('SELECT 1');
    console.log('[pg] user=postgres password=postgres → ✅ OK');
  } catch (e) {
    console.log('[pg] user=postgres password=postgres → ❌', e.message);
  } finally { p.end(); }
}

async function testMysql() {
  try {
    const c = await mysql.createConnection('mysql://root:123456@127.0.0.1:3306');
    await c.execute('SELECT 1');
    console.log('[mysql] user=root no-password → ✅ OK');
    await c.end();
  } catch (e) {
    console.log('[mysql] user=root no-password → ❌', e.message);
  }
}

(async () => {
  await testPostgres();
  await testMysql();
})();
