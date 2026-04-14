alter table species add column common_diseases varchar(255);

update species
set common_diseases = case code
    when 'RHV-YELLOW' then '刺激隐核虫、弧菌性肠炎'
    when 'POMPANO' then '链球菌病、鳃部寄生虫'
    when 'GROUPER' then '虹彩病毒、诺卡氏菌病'
    when 'SEABASS' then '弧菌病、烂鳃病'
    else common_diseases
end
where common_diseases is null or trim(common_diseases) = '';
