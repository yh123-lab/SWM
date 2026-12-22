# -*- coding: utf-8 -*-
"""生成课程设计演示数据：7 天出入库流水 + 一张已完成盘点单 + 一张待录入盘点单。
只负责生成 SQL 文本，由 mysql 客户端执行。"""
import io, datetime

START = {
    'SKU0001': 120, 'SKU0002': 8, 'SKU0003': 200,
    'SKU0004': 5, 'SKU0005': 450, 'SKU0006': 0,
}
# (日期, 类型 IN/OUT/CHECK_GAIN, sku, 数量)
OPS = [
    ('2026-12-16', 'IN',  'SKU0001', 60, '供应商补货入库'),
    ('2026-12-16', 'OUT', 'SKU0003', 25, '门店调拨出库'),
    ('2026-12-16', 'IN',  'SKU0005', 80, '供应商补货入库'),
    ('2026-12-17', 'OUT', 'SKU0001', 40, '电商订单出库'),
    ('2026-12-17', 'IN',  'SKU0006', 120, '新品到货入库'),
    ('2026-12-17', 'OUT', 'SKU0005', 60, '电商订单出库'),
    ('2026-12-18', 'IN',  'SKU0002', 200, '批量采购入库'),
    ('2026-12-18', 'OUT', 'SKU0006', 90, '渠道批发出库'),
    ('2026-12-18', 'OUT', 'SKU0001', 20, '电商订单出库'),
    ('2026-12-19', 'IN',  'SKU0003', 60, '供应商补货入库'),
    ('2026-12-19', 'OUT', 'SKU0002', 120, '渠道批发出库'),
    ('2026-12-19', 'IN',  'SKU0004', 15, '供应商补货入库'),
    ('2026-12-19', 'OUT', 'SKU0006', 30, '门店调拨出库'),
    ('2026-12-20', 'OUT', 'SKU0005', 50, '电商订单出库'),
    ('2026-12-20', 'IN',  'SKU0006', 25, '供应商补货入库'),
    ('2026-12-20', 'OUT', 'SKU0003', 35, '电商订单出库'),
    ('2026-12-21', 'IN',  'SKU0003', 30, '供应商补货入库'),
    ('2026-12-21', 'OUT', 'SKU0004', 10, '渠道批发出库'),
    ('2026-12-21', 'CHECK_GAIN', 'SKU0004', 3, '盘点盘盈自动调整'),
    ('2026-12-22', 'IN',  'SKU0005', 60, '供应商补货入库'),
    ('2026-12-22', 'OUT', 'SKU0001', 40, '电商订单出库'),
    ('2026-12-22', 'OUT', 'SKU0002', 80, '渠道批发出库'),
    ('2026-12-22', 'OUT', 'SKU0004', 5, '门店调拨出库'),
]

qty = dict(START)
lines = []
lines.append('USE smart_warehouse;')
lines.append('SET NAMES utf8mb4;')
lines.append('DELETE FROM stock_movement;')
lines.append('DELETE FROM stock_order;')
lines.append('DELETE FROM stocktake_item;')
lines.append('DELETE FROM stocktake_order;')
lines.append('DELETE FROM alert_record;')
lines.append('UPDATE inventory SET quantity = CASE sku_code '
             + ' '.join("WHEN '%s' THEN %d" % (k, v) for k, v in START.items())
             + " ELSE quantity END, last_check_time = NULL, version = 0;")

seq = 0
for day, typ, sku, q, remark in OPS:
    seq += 1
    ts = day.replace('-', '') + '%02d%02d%02d' % (9 + seq % 8, (seq * 7) % 60, (seq * 13) % 60)
    if typ == 'IN':
        order_no, order_type, biz_type, change, op = 'IN' + ts, 'IN', 'IN', q, '仓管员'
        status = 'COMPLETED'
    elif typ == 'OUT':
        order_no, order_type, biz_type, change, op = 'OUT' + ts, 'OUT', 'OUT', -q, '仓管员'
        status = 'COMPLETED'
    else:
        order_no, order_type, biz_type, change, op = 'PD' + ts, 'CHECK', 'CHECK_GAIN', q, '系统管理员'
        status = 'COMPLETED'
    before = qty[sku]
    after = before + change
    qty[sku] = after
    dt = "'%s %02d:%02d:%02d'" % (day, 9 + seq % 8, (seq * 7) % 60, (seq * 13) % 60)
    lines.append(
        "INSERT INTO stock_order(order_no,order_type,sku_code,quantity,status,operator,remark,create_time,update_time) "
        "VALUES('%s','%s','%s',%d,'%s','%s','%s',%s,%s);" % (order_no, order_type, sku, q, status, op, remark, dt, dt))
    lines.append(
        "INSERT INTO stock_movement(sku_code,biz_type,biz_no,change_qty,before_qty,after_qty,operator,remark,create_time) "
        "VALUES('%s','%s','%s',%d,%d,%d,'%s','%s',%s);" % (sku, biz_type, order_no, change, before, after, op, remark, dt))

# 已完成盘点单（2026-12-21，SKU0004 盘盈 3）
lines.append("INSERT INTO stocktake_order(take_no,warehouse_id,status,operator,remark,create_time,submit_time) "
             "VALUES('PD202612211830001','1','SUBMITTED','系统管理员','季度抽盘：平板电脑与耳机',"
             "'2026-12-21 18:30:00','2026-12-21 19:05:00');")
book_items = [('SKU0001', 80), ('SKU0002', 8), ('SKU0003', 230),
              ('SKU0004', 10), ('SKU0005', 420), ('SKU0006', 25)]
for sku, book in book_items:
    actual = 13 if sku == 'SKU0004' else book
    diff = actual - book
    lines.append("INSERT INTO stocktake_item(take_no,sku_code,book_qty,actual_qty,diff_qty) "
                 "VALUES('PD202612211830001','%s',%d,%d,%d);"
                 % (sku, book, actual, diff))

# 待录入盘点单（今天，草稿状态，供演示“录入实盘数量”）
lines.append("INSERT INTO stocktake_order(take_no,warehouse_id,status,operator,remark,create_time) "
             "VALUES('PD202612221015001','1','DRAFT','仓管员','月度全盘（进行中）','2026-12-22 10:15:00');")
for sku, _ in book_items:
    lines.append("INSERT INTO stocktake_item(take_no,sku_code,book_qty,actual_qty,diff_qty) "
                 "VALUES('PD202612221015001','%s',%d,%d,0);" % (sku, qty[sku], qty[sku]))

for _k, _v in qty.items():
    lines.append("UPDATE inventory SET quantity = %d WHERE sku_code = '%s';" % (_v, _k))
lines.append('UPDATE inventory SET last_check_time = %s WHERE sku_code = %s;' % ("'2026-12-21 19:05:00'", "'SKU0004'"))
lines.append('SELECT sku_code, quantity, locked_quantity FROM inventory ORDER BY sku_code;')

out = '\n'.join(lines) + '\n'
io.open(r'C:\Users\张胜雄\Desktop\smart-warehouse\demo-data.sql', 'w', encoding='utf-8').write(out)
print('\n'.join('%s -> %d' % (k, v) for k, v in qty.items()))
print('lines', len(lines))

