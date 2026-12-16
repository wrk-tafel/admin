-- The amount a household actually paid when it could only pay part of the cost contribution on the
-- ticket monitor control. Only set together with cost_contribution_paid = false; null there means
-- nothing was paid. When the distribution closes, only the shortfall (cost contribution minus this
-- amount) is added to the household's pending cost contribution instead of the full amount.
alter table distributions_households
    add column if not exists cost_contribution_paid_amount numeric;
