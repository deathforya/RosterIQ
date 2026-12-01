import { cn } from '../../utils/cn.js'
import { badgeVariants } from '../../utils/badgeVariants.js'

function Badge({ className, variant, ...props }) {
  return <span className={cn(badgeVariants({ variant, className }))} {...props} />
}

export { Badge }
