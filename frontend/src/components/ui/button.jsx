import { Slot } from '@radix-ui/react-slot'
import { cn } from '../../utils/cn.js'
import { buttonVariants } from '../../utils/buttonVariants.js'

function Button({ className, variant, size, asChild = false, ...props }) {
  const Component = asChild ? Slot : 'button'
  return (
    <Component
      className={cn(buttonVariants({ variant, size, className }))}
      {...props}
    />
  )
}

export { Button }
