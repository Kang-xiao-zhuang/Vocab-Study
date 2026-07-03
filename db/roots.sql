-- Root/affix reference data (powers the 词根家族 / root-family study page).
-- Run once in the `vocab` database. Safe to re-run (drops + recreates the two tables).

USE vocab;

DROP TABLE IF EXISTS root_word;
DROP TABLE IF EXISTS root;

CREATE TABLE root (
  id      BIGINT       NOT NULL AUTO_INCREMENT,
  code    VARCHAR(64)  NOT NULL,      -- e.g. "spec·spect"
  meaning VARCHAR(128) NOT NULL,      -- e.g. "看 / to look"
  origin  VARCHAR(128),              -- etymology note
  PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE root_word (
  id        BIGINT       NOT NULL AUTO_INCREMENT,
  root_id   BIGINT       NOT NULL,
  term      VARCHAR(64)  NOT NULL,
  phonetic  VARCHAR(64),
  breakdown VARCHAR(255),            -- "in-(向内)+spect(看)→往里看" / engra mnemonic
  meaning   VARCHAR(255),
  PRIMARY KEY (id),
  KEY idx_root_word (root_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

INSERT INTO root (id, code, meaning, origin) VALUES
  (1, 'spec·spect', '看 / to look',  '拉丁 specere(看)'),
  (2, 'port',        '拿·运 / carry', '拉丁 portare(搬运)'),
  (3, 'dict',        '说 / say',      '拉丁 dicere(说)'),
  (4, 'ject',        '扔 / throw',    '拉丁 jacere(投掷)'),
  (5, 'scrib·script','写 / write',    '拉丁 scribere(写)'),
  (6, 'vis·vid',     '看·见 / see',   '拉丁 videre(看)'),
  (7, 'duc·duct',    '引导 / lead',   '拉丁 ducere(引领)'),
  (8, 'tract',       '拉 / pull',     '拉丁 trahere(拉)');

INSERT INTO root_word (root_id, term, breakdown, meaning) VALUES
  (1, 'inspect',    'in-(向内)+spect(看)→往里看',      '检查'),
  (1, 'spectator',  'spect(看)+-ator(人)→观看的人',    '观众'),
  (1, 'prospect',   'pro-(向前)+spect(看)→向前看',      '前景'),
  (1, 'respect',    're-(反复)+spect(看)→反复看重',     '尊重'),
  (1, 'suspect',    'sus-(在下)+spect(看)→暗中打量',    '怀疑'),
  (1, 'spectacle',  'spect(看)+-acle(物)→供观看之物',   '奇观'),

  (2, 'import',     'im-(向内)+port(运)→运进来',        '进口'),
  (2, 'export',     'ex-(向外)+port(运)→运出去',        '出口'),
  (2, 'transport',  'trans-(横过)+port(运)→运过去',     '运输'),
  (2, 'portable',   'port(运)+-able(能…的)→能被搬的',   '便携的'),
  (2, 'support',    'sup-(在下)+port(拿)→在下面托住',   '支持'),
  (2, 'report',     're-(回)+port(拿)→拿回消息',        '报告'),

  (3, 'dictate',    'dict(说)+-ate(动词)→说出让人记',   '口述·命令'),
  (3, 'predict',    'pre-(预先)+dict(说)→预先说',       '预言'),
  (3, 'contradict', 'contra-(相反)+dict(说)→说反话',    '反驳'),
  (3, 'dictionary', 'dict(说)+-ionary(…集)→说法汇集',   '词典'),
  (3, 'verdict',    'ver-(真实)+dict(说)→说出真相',     '裁决'),

  (4, 'inject',     'in-(向内)+ject(扔)→扔进去',        '注射'),
  (4, 'eject',      'e-(向外)+ject(扔)→扔出去',         '弹出'),
  (4, 'reject',     're-(往回)+ject(扔)→扔回去',        '拒绝'),
  (4, 'project',    'pro-(向前)+ject(扔)→向前投',       '投射·项目'),
  (4, 'subject',    'sub-(在下)+ject(扔)→置于其下',     '主题·使服从'),

  (5, 'describe',   'de-(向下)+scribe(写)→写下来',      '描述'),
  (5, 'prescribe',  'pre-(预先)+scribe(写)→预先写明',   '开处方'),
  (5, 'manuscript', 'manu-(手)+script(写)→手写的',      '手稿'),
  (5, 'subscribe',  'sub-(在下)+scribe(写)→在下面签名', '订阅'),
  (5, 'transcript', 'trans-(转)+script(写)→转写成文',   '誊本·成绩单'),

  (6, 'vision',     'vis(看)+-ion(名词)→看的能力',      '视觉·远见'),
  (6, 'visible',    'vis(看)+-ible(能…的)→能被看见的',  '可见的'),
  (6, 'revise',     're-(再)+vis(看)→再看一遍',         '修订'),
  (6, 'supervise',  'super-(在上)+vis(看)→从上面看',    '监督'),
  (6, 'evident',    'e-(向外)+vid(看)→显露出来看得见',  '明显的'),

  (7, 'conduct',    'con-(共同)+duct(引导)→一起引导',   '引导·实施'),
  (7, 'introduce',  'intro-(向内)+duce(引导)→引进来',   '介绍'),
  (7, 'reduce',     're-(往回)+duce(引导)→往回引',      '减少'),
  (7, 'produce',    'pro-(向前)+duce(引导)→向前引出',   '生产'),
  (7, 'educate',    'e-(向外)+duc(引导)+-ate→把潜能引出','教育'),

  (8, 'attract',    'at-(朝向)+tract(拉)→拉向自己',     '吸引'),
  (8, 'extract',    'ex-(向外)+tract(拉)→拉出来',       '提取'),
  (8, 'contract',   'con-(一起)+tract(拉)→拉到一起',    '合同·收缩'),
  (8, 'subtract',   'sub-(在下)+tract(拉)→拿走',        '减去'),
  (8, 'distract',   'dis-(分开)+tract(拉)→把注意力拉开','分心');

INSERT INTO root (id, code, meaning, origin) VALUES
  (9,  'ceive·cept', '拿·取 / take',  '拉丁 capere(拿)'),
  (10, 'fer',         '拿·带 / carry', '拉丁 ferre(带)'),
  (11, 'mit·miss',    '送·放 / send',  '拉丁 mittere(送)'),
  (12, 'pel·puls',    '推 / drive',    '拉丁 pellere(推)'),
  (13, 'pon·pos',     '放 / place',    '拉丁 ponere(放)'),
  (14, 'sist·st',     '站·立 / stand', '拉丁 stare(站)'),
  (15, 'ven·vent',    '来 / come',     '拉丁 venire(来)'),
  (16, 'cur·curs',    '跑 / run',      '拉丁 currere(跑)'),
  (17, 'fac·fect',    '做 / make',     '拉丁 facere(做)'),
  (18, 'struct',      '建造 / build',  '拉丁 struere(建)');

INSERT INTO root_word (root_id, term, breakdown, meaning) VALUES
  (9,  'receive',    're-(往回)+ceive(拿)→拿回来',       '收到'),
  (9,  'accept',     'ac-(朝向)+cept(拿)→拿过来',        '接受'),
  (9,  'except',     'ex-(向外)+cept(拿)→拿出去→除外',   '除…外'),
  (9,  'concept',    'con-(一起)+cept(拿)→心里抓住',     '概念'),
  (9,  'deceive',    'de-(离开)+ceive(拿)→拿走→蒙骗',    '欺骗'),

  (10, 'transfer',  'trans-(横过)+fer(带)→带过去',      '转移'),
  (10, 'prefer',    'pre-(在前)+fer(带)→摆前面',        '更喜欢'),
  (10, 'refer',     're-(回)+fer(带)→带回去指向',       '提及·参考'),
  (10, 'offer',     'of-(朝向)+fer(带)→拿到面前',       '提供'),
  (10, 'differ',    'dif-(分开)+fer(带)→分开带→不同',   '不同'),

  (11, 'submit',    'sub-(在下)+mit(送)→送到下面',      '提交·服从'),
  (11, 'permit',    'per-(穿过)+mit(送)→让通过',        '允许'),
  (11, 'admit',     'ad-(朝向)+mit(送)→放进来',         '承认·准入'),
  (11, 'mission',   'miss(送)+-ion(名词)→被派的任务',   '任务'),
  (11, 'dismiss',   'dis-(离开)+miss(送)→送走',         '解散·驳回'),
  (11, 'transmit',  'trans-(横过)+mit(送)→送过去',      '传送'),

  (12, 'expel',     'ex-(向外)+pel(推)→推出去',         '驱逐'),
  (12, 'compel',    'com-(加强)+pel(推)→强推',          '强迫'),
  (12, 'repel',     're-(往回)+pel(推)→推回去',         '击退·排斥'),
  (12, 'impulse',   'im-(向内)+puls(推)→内心一推',      '冲动'),
  (12, 'pulse',     'puls(推)→血液推动',               '脉搏'),

  (13, 'compose',   'com-(一起)+pos(放)→放到一起',      '组成·作曲'),
  (13, 'expose',    'ex-(向外)+pos(放)→放到外面',       '暴露'),
  (13, 'propose',   'pro-(向前)+pos(放)→摆出来',        '提议·求婚'),
  (13, 'deposit',   'de-(向下)+posit(放)→放下存起',     '存款'),
  (13, 'position',  'pos(放)+-ition(名词)→放置的地方',  '位置'),

  (14, 'assist',    'as-(朝向)+sist(站)→站旁边帮忙',    '协助'),
  (14, 'resist',    're-(反)+sist(站)→站着对抗',        '抵抗'),
  (14, 'insist',    'in-(在上)+sist(站)→坚持站着',      '坚持'),
  (14, 'consist',   'con-(一起)+sist(站)→站在一起构成', '组成'),
  (14, 'stable',    'st(站)+-able→站得稳的',           '稳定的'),

  (15, 'prevent',   'pre-(预先)+vent(来)→先来挡住',     '阻止'),
  (15, 'invent',    'in-(向内)+vent(来)→想法进来',      '发明'),
  (15, 'event',     'e-(向外)+vent(来)→发生出来的事',   '事件'),
  (15, 'convenient','con-(一起)+ven(来)→凑到一起',      '方便的'),
  (15, 'avenue',    'a-(朝向)+ven(来)→走来的路',        '大道'),

  (16, 'occur',     'oc-(朝向)+cur(跑)→跑过来发生',     '发生'),
  (16, 'current',   'cur(跑)+-ent→在流动的',           '当前的·水流'),
  (16, 'recur',     're-(反复)+cur(跑)→反复跑来',       '再发生'),
  (16, 'excursion', 'ex-(向外)+curs(跑)+-ion→跑出去',   '远足'),

  (17, 'factory',   'fac(做)+-tory(地点)→做东西的地方', '工厂'),
  (17, 'effect',    'ef-(向外)+fect(做)→做出的结果',    '效果'),
  (17, 'perfect',   'per-(彻底)+fect(做)→做到底',       '完美的'),
  (17, 'defect',    'de-(向下)+fect(做)→没做好',        '缺陷'),
  (17, 'manufacture','manu-(手)+fact(做)→手工做',       '制造'),

  (18, 'construct', 'con-(一起)+struct(建)→搭到一起',   '建造'),
  (18, 'instruct',  'in-(在上)+struct(建)→在上搭建→教', '指导'),
  (18, 'structure', 'struct(建)+-ure(名词)→建起来的',   '结构'),
  (18, 'destruct',  'de-(反)+struct(建)→反建→拆',       '破坏'),
  (18, 'obstruct',  'ob-(反对)+struct(建)→挡着建',      '阻塞');

-- ===== Prefixes & suffixes (词缀) =====
DROP TABLE IF EXISTS affix;
CREATE TABLE affix (
  id       BIGINT       NOT NULL AUTO_INCREMENT,
  code     VARCHAR(32)  NOT NULL,      -- "un-" / "-able"
  kind     VARCHAR(8)   NOT NULL,      -- prefix | suffix
  meaning  VARCHAR(64)  NOT NULL,
  examples VARCHAR(255),               -- "word 释义;word 释义"
  PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

INSERT INTO affix (code, kind, meaning, examples) VALUES
  ('un-',    'prefix', '不 / 否定',    'unhappy 不开心;unable 不能;undo 撤销'),
  ('re-',    'prefix', '再 / 回',      'return 返回;rewrite 重写;replay 重播'),
  ('pre-',   'prefix', '预先 / 前',    'preview 预览;predict 预言;prepare 准备'),
  ('dis-',   'prefix', '否定 / 分开',  'disagree 不同意;dislike 不喜欢;disappear 消失'),
  ('im-·in-','prefix', '不;向内',      'impossible 不可能;invisible 看不见;import 进口'),
  ('ex-',    'prefix', '向外 / 前',    'exit 出口;export 出口;expand 扩张'),
  ('trans-', 'prefix', '横过 / 转',    'transport 运输;transform 变形;translate 翻译'),
  ('sub-',   'prefix', '在下 / 次',    'subway 地铁;submarine 潜艇;subtract 减去'),
  ('inter-', 'prefix', '在…之间',      'internet 互联网;international 国际的;interact 互动'),
  ('pro-',   'prefix', '向前',        'progress 前进;promote 提升;project 项目'),
  ('-able',  'suffix', '能…的',        'readable 可读的;comfortable 舒适的;portable 便携的'),
  ('-er·-or','suffix', '人 / 物',      'teacher 老师;actor 演员;driver 司机'),
  ('-tion',  'suffix', '名词(动作)',   'action 行动;decision 决定;education 教育'),
  ('-ful',   'suffix', '充满…的',      'helpful 有用的;beautiful 美丽的;careful 仔细的'),
  ('-less',  'suffix', '无…的',        'hopeless 无望的;careless 粗心的;endless 无尽的'),
  ('-ment',  'suffix', '名词(结果)',   'movement 运动;agreement 协议;development 发展'),
  ('-ness',  'suffix', '名词(性质)',   'happiness 幸福;kindness 善良;darkness 黑暗'),
  ('-ly',    'suffix', '…地 / 副词',   'quickly 快速地;happily 快乐地;slowly 缓慢地'),
  ('-ize',   'suffix', '使…化',        'realize 意识到;organize 组织;modernize 现代化'),
  ('-ive',   'suffix', '…的(性质)',    'active 积极的;creative 有创造力的;positive 积极的');

INSERT INTO affix (code, kind, meaning, examples) VALUES
  ('de-',     'prefix', '向下 / 去除',  'decline 下降;decode 解码;destroy 摧毁'),
  ('en-',     'prefix', '使…',          'enable 使能够;enrich 使富有;enlarge 扩大'),
  ('fore-',   'prefix', '前 / 预先',    'forecast 预报;foresee 预见;foreword 前言'),
  ('mis-',    'prefix', '错误',         'mistake 错误;misunderstand 误解;misuse 误用'),
  ('non-',    'prefix', '非 / 不',      'nonstop 不停的;nonsense 胡说;nonprofit 非营利'),
  ('over-',   'prefix', '过度 / 在上',  'overwork 过劳;overcome 克服;overlook 忽视'),
  ('under-',  'prefix', '在下 / 不足',  'underline 下划线;understand 理解;underestimate 低估'),
  ('co-',     'prefix', '共同',         'cooperate 合作;coexist 共存;coworker 同事'),
  ('anti-',   'prefix', '反对',         'antiwar 反战;antibody 抗体;antisocial 反社会的'),
  ('auto-',   'prefix', '自己 / 自动',  'automatic 自动的;autograph 亲笔签名;autobiography 自传'),
  ('bi-',     'prefix', '二 / 双',      'bicycle 自行车;bilingual 双语的;binary 二进制'),
  ('micro-',  'prefix', '微小',         'microscope 显微镜;microphone 麦克风;microwave 微波'),
  ('multi-',  'prefix', '多',           'multimedia 多媒体;multiple 多重的;multiply 乘'),
  ('semi-',   'prefix', '半',           'semicircle 半圆;semifinal 半决赛;semicolon 分号'),
  ('super-',  'prefix', '超 / 在上',    'superman 超人;supermarket 超市;superior 上级的'),
  ('tele-',   'prefix', '远',           'telephone 电话;television 电视;telescope 望远镜'),
  ('post-',   'prefix', '在后 / 之后',  'postpone 推迟;postwar 战后的;postscript 附言'),
  ('con-·com-','prefix','共同 / 加强',  'connect 连接;combine 结合;collect 收集'),
  ('-ity',   'suffix', '名词(性质)',   'ability 能力;reality 现实;activity 活动'),
  ('-ist',   'suffix', '人(…者)',       'artist 艺术家;scientist 科学家;tourist 游客'),
  ('-ism',   'suffix', '主义 / …性',    'tourism 旅游业;realism 现实主义;heroism 英雄主义'),
  ('-al',    'suffix', '…的 / 名词',    'natural 自然的;personal 个人的;arrival 到达'),
  ('-ous',   'suffix', '充满…的',       'famous 著名的;dangerous 危险的;nervous 紧张的'),
  ('-y',     'suffix', '…的',           'rainy 多雨的;cloudy 多云的;healthy 健康的'),
  ('-en',    'suffix', '使…',           'widen 加宽;strengthen 加强;shorten 缩短'),
  ('-ify',   'suffix', '使…',           'simplify 简化;clarify 澄清;identify 识别'),
  ('-ent·-ant','suffix','…的 / 人',      'different 不同的;important 重要的;assistant 助手'),
  ('-ance·-ence','suffix','名词',        'importance 重要性;difference 差别;silence 沉默'),
  ('-ship',  'suffix', '身份 / 状态',   'friendship 友谊;relationship 关系;leadership 领导力'),
  ('-hood',  'suffix', '状态 / 时期',   'childhood 童年;neighborhood 邻里;brotherhood 手足情'),
  ('-ward',  'suffix', '朝…方向',       'forward 向前;backward 向后;upward 向上'),
  ('-wise',  'suffix', '方向 / 在…方面','clockwise 顺时针;otherwise 否则;likewise 同样地'),
  ('-logy',  'suffix', '…学',           'biology 生物学;psychology 心理学;geology 地质学'),
  ('-fy',    'suffix', '使…成',         'satisfy 使满意;beautify 美化;classify 分类');
